use jni::objects::JClass;
use jni::sys::{jboolean, jfloat, jfloatArray, jint, JNI_TRUE};
use jni::JNIEnv;
use std::sync::Mutex;

#[derive(Clone, Copy)]
struct Spring120Hz {
    value: f32,
    velocity: f32,
    target: f32,
    stiffness: f32,
    damping: f32,
}

impl Spring120Hz {
    const fn new(initial: f32, stiffness: f32, damping: f32) -> Self {
        Self {
            value: initial,
            velocity: 0.0,
            target: initial,
            stiffness,
            damping,
        }
    }

    #[inline(always)]
    fn step(&mut self, dt: f32) -> bool {
        let dt_clamped = dt.clamp(0.001, 0.033);
        let force = -self.stiffness * (self.value - self.target);
        let damp = -self.damping * self.velocity;
        let accel = force + damp;
        self.velocity += accel * dt_clamped;
        self.value += self.velocity * dt_clamped;

        if (self.value - self.target).abs() < 0.04 && self.velocity.abs() < 0.15 {
            self.value = self.target;
            self.velocity = 0.0;
            false
        } else {
            true
        }
    }
}

#[derive(Clone, Copy, PartialEq, Eq)]
#[repr(i32)]
enum IslandMode {
    Idle = 0,
    Music = 1,
    ScreenRec = 2,
    SilentVol = 3,
    QuickReply = 4,
    Charging67W = 5,
    GameTurbo = 6,
}

impl IslandMode {
    fn from_i32(v: i32) -> Self {
        match v {
            1 => Self::Music,
            2 => Self::ScreenRec,
            3 => Self::SilentVol,
            4 => Self::QuickReply,
            5 => Self::Charging67W,
            6 => Self::GameTurbo,
            _ => Self::Idle,
        }
    }
}

struct HyperEngineState {
    screen_w: f32,
    screen_h: f32,
    density: f32,
    is_landscape: bool,

    primary_mode: IslandMode,
    secondary_mode: IslandMode,
    expanded: bool,
    split_around_camera: bool,
    auto_hide_portrait_idle: bool,

    x1: Spring120Hz,
    y1: Spring120Hz,
    w1: Spring120Hz,
    h1: Spring120Hz,
    alpha1: Spring120Hz,

    x2: Spring120Hz,
    y2: Spring120Hz,
    w2: Spring120Hz,
    h2: Spring120Hz,
    alpha2: Spring120Hz,
}

impl HyperEngineState {
    const fn new() -> Self {
        Self {
            screen_w: 1080.0,
            screen_h: 2400.0,
            density: 2.75,
            is_landscape: false,
            primary_mode: IslandMode::Idle,
            secondary_mode: IslandMode::Idle,
            expanded: false,
            split_around_camera: false,
            auto_hide_portrait_idle: false,

            x1: Spring120Hz::new(540.0, 380.0, 27.0),
            y1: Spring120Hz::new(34.0, 380.0, 27.0),
            w1: Spring120Hz::new(88.0, 380.0, 27.0),
            h1: Spring120Hz::new(88.0, 380.0, 27.0),
            alpha1: Spring120Hz::new(1.0, 420.0, 30.0),

            x2: Spring120Hz::new(720.0, 360.0, 26.0),
            y2: Spring120Hz::new(34.0, 360.0, 26.0),
            w2: Spring120Hz::new(0.0, 360.0, 26.0),
            h2: Spring120Hz::new(88.0, 360.0, 26.0),
            alpha2: Spring120Hz::new(0.0, 420.0, 30.0),
        }
    }

    fn dp(&self, v: f32) -> f32 {
        v * self.density
    }

    fn recompute_targets(&mut self) {
        let cam_center_x = self.screen_w * 0.5;
        let top_y = if self.is_landscape { self.dp(10.0) } else { self.dp(11.0) };
        let base_h = self.dp(34.0);
        let cam_dia = self.dp(24.0);
        let min_gap = self.dp(10.0);
        let safe_margin = self.dp(74.0);

        let has_primary = self.primary_mode != IslandMode::Idle;
        let has_secondary = self.secondary_mode != IslandMode::Idle;

        let (mut target_w1, mut target_h1, mut target_a1) = if !has_primary {
            if self.is_landscape {
                (self.dp(136.0), base_h, 1.0)
            } else if self.auto_hide_portrait_idle {
                (cam_dia, cam_dia, 0.0)
            } else {
                (self.dp(36.0), self.dp(36.0), 1.0)
            }
        } else if self.expanded {
            let max_exp_w = (self.screen_w - self.dp(32.0)).min(self.dp(380.0));
            let exp_h = match self.primary_mode {
                IslandMode::QuickReply => self.dp(156.0),
                IslandMode::Music | IslandMode::ScreenRec => self.dp(144.0),
                _ => self.dp(112.0),
            };
            (max_exp_w, exp_h, 1.0)
        } else {
            let w = match self.primary_mode {
                IslandMode::Music => self.dp(178.0),
                IslandMode::ScreenRec => self.dp(156.0),
                IslandMode::SilentVol => self.dp(194.0),
                IslandMode::QuickReply => self.dp(204.0),
                IslandMode::Charging67W => self.dp(172.0),
                IslandMode::GameTurbo => self.dp(186.0),
                IslandMode::Idle => self.dp(36.0),
            };
            (w, base_h, 1.0)
        };

        let (mut target_x1, mut target_x2, mut target_w2, mut target_h2, mut target_a2) =
            if has_primary && has_secondary && !self.expanded {
                let sec_w = self.dp(42.0);
                if self.split_around_camera {
                    let left_w = target_w1.min(cam_center_x - safe_margin - min_gap);
                    target_w1 = left_w.max(self.dp(96.0));
                    let x1 = cam_center_x - (cam_dia * 0.5) - min_gap - (target_w1 * 0.5);
                    let x2 = cam_center_x + (cam_dia * 0.5) + min_gap + (sec_w * 0.5);
                    (x1, x2, sec_w, base_h, 1.0)
                } else {
                    let max_allowed_total = self.screen_w - (safe_margin * 2.0);
                    if target_w1 + min_gap + sec_w > max_allowed_total {
                        target_w1 = (max_allowed_total - min_gap - sec_w).max(self.dp(110.0));
                    }
                    let total_span = target_w1 + min_gap + sec_w;
                    let left_edge = cam_center_x - (total_span * 0.5);
                    let x1 = left_edge + (target_w1 * 0.5);
                    let x2 = left_edge + target_w1 + min_gap + (sec_w * 0.5);
                    (x1, x2, sec_w, base_h, 1.0)
                }
            } else {
                (cam_center_x, cam_center_x + self.dp(90.0), 0.0, base_h, 0.0)
            };

        let half_w1 = target_w1 * 0.5;
        let edge_pad = self.dp(12.0);
        if target_x1 - half_w1 < edge_pad {
            target_x1 = edge_pad + half_w1;
        }
        if target_x1 + half_w1 > self.screen_w - edge_pad {
            target_x1 = self.screen_w - edge_pad - half_w1;
        }

        if target_a2 > 0.5 {
            let half_w2 = target_w2 * 0.5;
            if target_x2 + half_w2 > self.screen_w - edge_pad {
                target_x2 = self.screen_w - edge_pad - half_w2;
                let max_x1_right = target_x2 - half_w2 - min_gap;
                if target_x1 + half_w1 > max_x1_right {
                    target_w1 = (max_x1_right - (target_x1 - half_w1)).max(self.dp(96.0));
                }
            }
        }

        self.x1.target = target_x1;
        self.y1.target = top_y;
        self.w1.target = target_w1;
        self.h1.target = target_h1;
        self.alpha1.target = target_a1;

        self.x2.target = target_x2;
        self.y2.target = top_y;
        self.w2.target = target_w2;
        self.h2.target = target_h2;
        self.alpha2.target = target_a2;
    }
}

static ENGINE: Mutex<HyperEngineState> = Mutex::new(HyperEngineState::new());

#[no_mangle]
pub extern "system" fn Java_com_dynamichyper_poco_RustEngine_nativeInit(
    _env: JNIEnv,
    _class: JClass,
) {
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Info)
            .with_tag("DynamicHyperRust"),
    );
    log::info!("DynamicHyper Rust Engine initialized for POCO M7 Pro 5G (Cortex-A78 120Hz)");
}

#[no_mangle]
pub extern "system" fn Java_com_dynamichyper_poco_RustEngine_nativeSetDisplayMetrics(
    _env: JNIEnv,
    _class: JClass,
    screen_w: jfloat,
    screen_h: jfloat,
    density: jfloat,
    is_landscape: jboolean,
) {
    if let Ok(mut state) = ENGINE.lock() {
        state.screen_w = screen_w.max(360.0);
        state.screen_h = screen_h.max(360.0);
        state.density = density.max(1.0);
        state.is_landscape = is_landscape == JNI_TRUE;
        if state.is_landscape && state.primary_mode == IslandMode::Idle {
            state.primary_mode = IslandMode::GameTurbo;
        }
        state.recompute_targets();
    }
}

#[no_mangle]
pub extern "system" fn Java_com_dynamichyper_poco_RustEngine_nativeSetState(
    _env: JNIEnv,
    _class: JClass,
    primary_mode: jint,
    secondary_mode: jint,
    expanded: jboolean,
    split_around_camera: jboolean,
    auto_hide_portrait_idle: jboolean,
) {
    if let Ok(mut state) = ENGINE.lock() {
        state.primary_mode = IslandMode::from_i32(primary_mode);
        state.secondary_mode = IslandMode::from_i32(secondary_mode);
        state.expanded = expanded == JNI_TRUE;
        state.split_around_camera = split_around_camera == JNI_TRUE;
        state.auto_hide_portrait_idle = auto_hide_portrait_idle == JNI_TRUE;
        state.recompute_targets();
    }
}

#[no_mangle]
pub extern "system" fn Java_com_dynamichyper_poco_RustEngine_nativeStep(
    env: JNIEnv,
    _class: JClass,
    dt_seconds: jfloat,
) -> jfloatArray {
    let mut out = [0.0f32; 12];
    if let Ok(mut state) = ENGINE.lock() {
        let a = state.x1.step(dt_seconds);
        let b = state.y1.step(dt_seconds);
        let c = state.w1.step(dt_seconds);
        let d = state.h1.step(dt_seconds);
        let e = state.alpha1.step(dt_seconds);

        let f = state.x2.step(dt_seconds);
        let g = state.y2.step(dt_seconds);
        let h = state.w2.step(dt_seconds);
        let i = state.h2.step(dt_seconds);
        let j = state.alpha2.step(dt_seconds);

        let is_animating = a || b || c || d || e || f || g || h || i || j;
        let hide_wifi_signal = if state.w1.value > state.dp(135.0) || state.alpha2.value > 0.2 {
            1.0
        } else {
            0.0
        };

        out[0] = state.x1.value;
        out[1] = state.y1.value;
        out[2] = state.w1.value;
        out[3] = state.h1.value;
        out[4] = state.alpha1.value;

        out[5] = state.x2.value;
        out[6] = state.y2.value;
        out[7] = state.w2.value;
        out[8] = state.h2.value;
        out[9] = state.alpha2.value;

        out[10] = hide_wifi_signal;
        out[11] = if is_animating { 1.0 } else { 0.0 };
    }

    let arr = env.new_float_array(12).expect("Failed to allocate float array");
    let _ = env.set_float_array_region(&arr, 0, &out);
    arr.into_raw()
}

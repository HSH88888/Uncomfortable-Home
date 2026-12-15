//! Java(`com.hsh.inconvenienthome.Core`) ↔ Rust(`ih_core::engine`) 다리.
//!
//! 함수는 딱 둘이다. 명령 하나를 넣으면 답 하나가 나온다.
//! `panic = abort` 로 빌드하므로 여기서는 절대 panic 이 나면 안 된다 —
//! 모든 실패는 빈 문자열이나 null 로 돌려준다.

use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;

/// `Core.nativeCall("todo.add\n회의")` → `"v1\nT\t회의\nS\tfont=gothic"`
#[no_mangle]
pub extern "system" fn Java_com_hsh_inconvenienthome_Core_nativeCall<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    cmd: JString<'local>,
) -> jstring {
    let input: String = match env.get_string(&cmd) {
        Ok(s) => s.into(),
        Err(_) => String::new(),
    };
    let out = ih_core::engine::call(&input);
    match env.new_string(out) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

/// `Core.nativeVersion()` → `"rust 1.0.0"`
#[no_mangle]
pub extern "system" fn Java_com_hsh_inconvenienthome_Core_nativeVersion<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jstring {
    let out = format!("rust {}", ih_core::VERSION);
    match env.new_string(out) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

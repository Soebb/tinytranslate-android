//! tinytranslate for the browser: the C API of the crate (`tinytranslate_core_load`, `tinytranslate_load`,
//! `tinytranslate_translate`, `tinytranslate_stream_*`) plus 16-byte-aligned buffers that JavaScript can fill
//! (model bytes, UTF-8 text) and optional Web Worker thread dispatch (`tinytranslate-mt.wasm`).

pub use tinytranslate;

/// Allocate `n` bytes, 16-byte aligned (model packs and UTF-8 buffers).
#[no_mangle]
pub extern "C" fn tinytranslate_alloc(n: usize) -> *mut u8 {
    let Ok(layout) = core::alloc::Layout::from_size_align(n.max(1), 16) else {
        return core::ptr::null_mut();
    };
    unsafe { std::alloc::alloc(layout) }
}

/// Free a buffer previously returned by `tinytranslate_alloc(n)`.
///
/// # Safety
/// `p` must have been allocated by `tinytranslate_alloc(n)` with the same `n` (or be null).
#[no_mangle]
pub unsafe extern "C" fn tinytranslate_dealloc(p: *mut u8, n: usize) {
    if p.is_null() {
        return;
    }
    if let Ok(layout) = core::alloc::Layout::from_size_align(n.max(1), 16) {
        unsafe { std::alloc::dealloc(p, layout) };
    }
}

/// Threads (the build with atomics, `tinytranslate-mt.wasm`): the page's Web Workers run the same module on shared
/// memory, each with its own stack and thread-local storage; tinytranslate's steps go to them through the host
/// parallel-for of the C API (`tinytranslate_set_parallel_for`).
#[cfg(target_feature = "atomics")]
mod threads {
    use core::ffi::c_void;

    /// `tinytranslate.h`: `void task(void *ctx, size_t i)`.
    type Task = unsafe extern "C" fn(ctx: *mut c_void, i: usize);

    #[link(wasm_import_module = "env")]
    extern "C" {
        /// The page's parallel-for: run `task(ctx, i)` for every `i in 0..n` on its workers and this thread
        /// (`task`: its function-table index), returning once all have run.
        fn parallel_for(n: usize, task: usize, ctx: *mut c_void);
    }

    unsafe extern "C" fn host(_user: *mut c_void, n: usize, task: Task, ctx: *mut c_void) {
        unsafe { parallel_for(n, task as usize, ctx) }
    }

    /// The parallel-for callback to pass to `tinytranslate_set_parallel_for`.
    #[no_mangle]
    pub extern "C" fn tinytranslate_web_parallel_for() -> unsafe extern "C" fn(*mut c_void, usize, Task, *mut c_void) {
        host
    }

    /// Execute one worker's slice of a step: `task(ctx, i)` (`task`, `ctx` as passed to `parallel_for`).
    ///
    /// # Safety
    /// `task` and `ctx` must come from an active `parallel_for` call that has not returned yet.
    #[no_mangle]
    pub unsafe extern "C" fn tinytranslate_web_task(task: usize, ctx: *mut c_void, i: usize) {
        let task: Task = unsafe { core::mem::transmute::<usize, Task>(task) };
        unsafe { task(ctx, i) }
    }
}

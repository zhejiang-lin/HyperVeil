// LSPosed native ABI. No inline hooks or firmware-specific offsets.
#include <android/log.h>
#include <cerrno>
#include <cstddef>
#include <cstdio>
#include <cstring>
#include <pthread.h>
#include <sys/socket.h>
#include <sys/un.h>
#include <unistd.h>

namespace {
constexpr char endpoint[] = "\0io.github.zhejianglin.hyperveil.status.1";
constexpr char greeting[] = "HyperVeil/0.1.3\n";
using Loaded = void (*)(const char*, void*);
struct NativeAPIEntries;

void report(const char* step, int error = 0) {
    __android_log_print(error ? ANDROID_LOG_WARN : ANDROID_LOG_INFO,
                        "HyperVeilNative", "0.1.3 %s pid=%d errno=%d", step, getpid(), error);
}

// Only a fixed version string. No commands, app lists, or privileged actions.
void* serve(void*) {
    const int server = socket(AF_UNIX, SOCK_STREAM | SOCK_CLOEXEC, 0);
    if (server < 0) {
        report("socket failed", errno);
        return nullptr;
    }
    sockaddr_un name{};
    name.sun_family = AF_UNIX;
    static_assert(sizeof(endpoint) <= sizeof(name.sun_path));
    memcpy(name.sun_path, endpoint, sizeof(endpoint) - 1);
    if (bind(server, reinterpret_cast<sockaddr*>(&name),
             offsetof(sockaddr_un, sun_path) + sizeof(endpoint) - 1) ||
        listen(server, 4)) {
        report("listen failed", errno);
        close(server);
        return nullptr;
    }
    report("status ready");
    for (;;) {
        const int client = accept4(server, nullptr, nullptr, SOCK_CLOEXEC | SOCK_NONBLOCK);
        if (client < 0) {
            if (errno == EINTR || errno == ECONNABORTED) continue;
            report("accept failed", errno);
            break;
        }
        send(client, greeting, sizeof(greeting) - 1, MSG_NOSIGNAL);
        close(client);
    }
    close(server);
    return nullptr;
}

void start() {
    char process[128]{};
    FILE* f = fopen("/proc/self/cmdline", "re");
    if (!f) { report("process check failed", errno); return; }
    size_t n = fread(process, 1, sizeof(process) - 1, f);
    fclose(f);
    if (!n || strcmp(process, "com.miui.home") || getuid() >= 100000) {
        report("skipped process");
        return;
    }
    pthread_t thread;
    int result = pthread_create(&thread, nullptr, serve, nullptr);
    if (result) report("thread failed", result);
    else pthread_detach(thread);
}
void onLoaded(const char*, void*) {}
} // namespace

extern "C" __attribute__((visibility("default"), used))
Loaded native_init(const NativeAPIEntries*) {
    report("native_init");
    static pthread_once_t once = PTHREAD_ONCE_INIT;
    pthread_once(&once, start);
    return onLoaded;
}

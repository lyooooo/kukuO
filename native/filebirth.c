#define _GNU_SOURCE
#include <jni.h>
#include <fcntl.h>
#include <errno.h>
#include <sys/stat.h>
#include <stdint.h>

// Negative results distinguish missing metadata from a failed probe.
// The caller owns the read-only descriptor. Never change its position.
enum { NOT_REGULAR=-4100, NO_BIRTH=-4101, INVALID_DATE=-4102 };
static jlong validate(const struct statx *info) {
    if (!(info->stx_mask & STATX_TYPE) || !S_ISREG(info->stx_mode)) return NOT_REGULAR;
    if (!(info->stx_mask & STATX_BTIME)) return NO_BIRTH;
    int64_t seconds = info->stx_btime.tv_sec;
    if (seconds <= 0 || seconds >= INT64_MAX / 1000 || info->stx_btime.tv_nsec >= 1000000000) return INVALID_DATE;
    return seconds * 1000 + info->stx_btime.tv_nsec / 1000000;
}
JNIEXPORT jlong JNICALL Java_app_weizhuang_biji_FileBirth_probe(JNIEnv *env, jclass type, jint fd) {
    (void)env;
    (void)type;
    if (fd < 0) return -EBADF;
    struct statx info = {0};
    int status;
    do {
        status = statx(fd, "", AT_EMPTY_PATH, STATX_BASIC_STATS | STATX_BTIME, &info);
    } while (status < 0 && errno == EINTR);
    if (status < 0) return -errno;
    return validate(&info);
}

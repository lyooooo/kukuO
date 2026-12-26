// Validation must never infer a birthday from another available timestamp.
#include "../native/filebirth.c"
#include <assert.h>

int main(void) {
    struct statx info = {0};
    info.stx_mode = S_IFREG;
    info.stx_mask = STATX_BASIC_STATS;
    info.stx_ctime.tv_sec = info.stx_mtime.tv_sec = info.stx_btime.tv_sec = 1700000000;
    assert(validate(&info) == NO_BIRTH);
    info.stx_mask |= STATX_BTIME;
    info.stx_btime.tv_nsec = 123456789;
    assert(validate(&info) == 1700000000123LL);
    info.stx_btime.tv_nsec = 1000000000;
    assert(validate(&info) == INVALID_DATE);
    info.stx_btime.tv_nsec = 0;
    info.stx_btime.tv_sec = 0;
    assert(validate(&info) == INVALID_DATE);
    info.stx_mode = S_IFIFO;
    assert(validate(&info) == NOT_REGULAR);
    return 0;
}

// The app uses only android::RefBase from libutils. It has no hardware module loader.
void *android_load_sphal_library(const char *name, int flags) {
    (void)name;
    (void)flags;
    return 0;
}

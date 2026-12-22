#include "metadata.h"

#ifdef __ANDROID__
extern int moi_player_name(void *buffer, int length, int capacity);
#else
static int moi_player_name(void *buffer, int length, int capacity) {
    (void)buffer; (void)length; (void)capacity;
    return 0;
}
#endif

static void register_metadata(SDL_Window *window) {
    (void)window;
    moi_plugin_bind("moi_metadata_copy", (void *)SDL_memcpy);
    // The Scheme library calls these directly. Native consumers use the provider table.
#define BIND(name) moi_plugin_bind(#name, (void *)name)
    BIND(moi_player_directory); BIND(moi_player_tags);
    BIND(moi_player_name); BIND(moi_player_cover);
#undef BIND
}

static const MoiMetadataV1 metadata = {
    .name = moi_player_name, .directory = moi_player_directory,
    .tags = moi_player_tags, .cover = moi_player_cover
};
static const MoiProvider providers[] = { MOI_PROVIDER("moi.metadata", 1, metadata) };
const MoiPluginV2 moi_moi_metadata_plugin = {
    .init = register_metadata, .providers = providers, .provider_count = SDL_arraysize(providers)
};

#pragma once
#include "moi_plugin.h"

// Input is a UTF-8 path of length bytes. Name, directory and tags return
// bytes written (up to capacity). Cover writes side*side*4 RGBA bytes and
// returns success. Zero denotes absence or failure. Safe on worker threads.
typedef struct {
    int (*name)(void *buffer, int length, int capacity);
    int (*directory)(void *buffer, int length, int capacity, int versioned);
    int (*tags)(void *buffer, int length, int capacity);
    int (*cover)(void *buffer, int length, int side);
} MoiMetadataV1;

#ifdef __cplusplus
extern "C" {
#endif
int moi_player_directory(void *buffer, int length, int capacity, int versioned);
int moi_player_tags(void *buffer, int length, int capacity);
int moi_player_cover(void *buffer, int length, int side);
#ifdef __cplusplus
}
#endif

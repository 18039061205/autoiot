package com.autoiot.cache;

public record DeviceCacheLookup(State state, DeviceCacheSnapshot device) {

    public enum State {
        HIT,
        NULL_CACHED,
        CACHE_MISS,
        BLOOM_MISS
    }

    public static DeviceCacheLookup hit(DeviceCacheSnapshot device) {
        return new DeviceCacheLookup(State.HIT, device);
    }

    public static DeviceCacheLookup of(State state) {
        return new DeviceCacheLookup(state, null);
    }
}

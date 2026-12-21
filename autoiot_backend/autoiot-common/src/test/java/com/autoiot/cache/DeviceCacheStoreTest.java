package com.autoiot.cache;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;

import com.fasterxml.jackson.databind.ObjectMapper;

class DeviceCacheStoreTest {

    @Test
    void populateBloomShouldNeverDeleteFilterDuringStartup() {
        RedissonClient client = mock(RedissonClient.class);
        @SuppressWarnings("unchecked")
        RBloomFilter<String> bloom = mock(RBloomFilter.class);
        when(client.<String>getBloomFilter(DeviceCacheStore.BLOOM_KEY)).thenReturn(bloom);
        DeviceCacheStore store = new DeviceCacheStore(client, new ObjectMapper());

        store.populateBloom(List.of("SN1", "SN2"));

        verify(bloom, never()).delete();
        verify(bloom).add(anyCollection());
    }
}

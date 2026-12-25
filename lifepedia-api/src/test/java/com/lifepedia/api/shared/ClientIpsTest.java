package com.lifepedia.api.shared;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpsTest {

    @Test
    void ipv4StaysWholeAndIpv6GroupsByTheSlash64() {
        assertThat(ClientIps.key("203.0.113.9")).isEqualTo("203.0.113.9");
        assertThat(ClientIps.key("2001:db8:1:2::1")).isEqualTo(ClientIps.key("2001:db8:1:2:abcd:ef01:2345:6789"));
        assertThat(ClientIps.key("2001:db8:1:2::1")).isNotEqualTo(ClientIps.key("2001:db8:1:3::1"));
        assertThat(ClientIps.key("::ffff:203.0.113.9")).isEqualTo("203.0.113.9");
        assertThat(ClientIps.key(null)).isEqualTo("?");
    }
}

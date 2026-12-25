package com.lifepedia.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** XFF só das redes privadas do Docker (nunca loopback/CGNAT); no dev o gateway 172.x também vale: forjar só da própria máquina. */
class TrustedProxiesTest {

    @Test
    void onlyDockerPrivateNetworksMayForwardTheClientIp() throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        for (PropertySource<?> source : new YamlPropertySourceLoader().load("app", new ClassPathResource("application.yml"))) {
            environment.getPropertySources().addLast(source);
        }
        Pattern proxies = Pattern.compile(environment.getRequiredProperty("server.tomcat.remoteip.internal-proxies"));

        assertThat(proxies.matcher("172.18.0.5").matches()).isTrue();
        assertThat(proxies.matcher("10.0.1.20").matches()).isTrue();
        assertThat(proxies.matcher("192.168.15.3").matches()).isTrue();
        assertThat(proxies.matcher("127.0.0.1").matches()).isFalse();
        assertThat(proxies.matcher("100.64.0.7").matches()).isFalse();
        assertThat(proxies.matcher("172.32.0.1").matches()).isFalse();
        assertThat(proxies.matcher("8.8.8.8").matches()).isFalse();
        assertThat(proxies.matcher("0:0:0:0:0:0:0:1").matches()).isFalse();
    }
}

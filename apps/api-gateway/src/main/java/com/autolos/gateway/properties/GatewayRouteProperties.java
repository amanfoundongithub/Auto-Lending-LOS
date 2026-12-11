package com.autolos.gateway.properties;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Setter
@Getter
@Configuration
@ConfigurationProperties(prefix = "gateway")
public class GatewayRouteProperties {

	private List<RouteDefinition> routes = new ArrayList<>();

    @Setter
    @Getter
    public static class RouteDefinition {
		private String pathPrefix;
		private String targetUri;

    }
}

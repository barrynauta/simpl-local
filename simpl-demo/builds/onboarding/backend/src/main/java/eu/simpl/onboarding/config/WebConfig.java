package eu.simpl.onboarding.config;

import eu.simpl.onboarding.web.RequestGuardFilter;
import eu.simpl.onboarding.web.RouteFilter;
import eu.simpl.onboarding.web.TraceContextFilter;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Filter order (D5): trace, route (404/405), Spring Security (401/403, order -100), guards (413/415/406), MVC. */
@Configuration
public class WebConfig {

    @Bean
    FilterRegistrationBean<TraceContextFilter> traceFilter() {
        FilterRegistrationBean<TraceContextFilter> bean = new FilterRegistrationBean<>(new TraceContextFilter());
        bean.setOrder(-300);
        bean.setDispatcherTypes(DispatcherType.REQUEST);
        return bean;
    }

    @Bean
    FilterRegistrationBean<RouteFilter> routeFilter(OnboardingProperties props) {
        FilterRegistrationBean<RouteFilter> bean = new FilterRegistrationBean<>(new RouteFilter(props.apiPort()));
        bean.setOrder(-200);
        bean.setDispatcherTypes(DispatcherType.REQUEST);
        return bean;
    }

    @Bean
    FilterRegistrationBean<RequestGuardFilter> guardFilter(OnboardingProperties props) {
        FilterRegistrationBean<RequestGuardFilter> bean =
                new FilterRegistrationBean<>(new RequestGuardFilter(props.maxBodyBytes()));
        bean.setOrder(10);
        bean.setDispatcherTypes(DispatcherType.REQUEST);
        return bean;
    }
}

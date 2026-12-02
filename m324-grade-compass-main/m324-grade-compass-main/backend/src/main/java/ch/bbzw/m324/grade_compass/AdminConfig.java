package ch.bbzw.m324.grade_compass;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class AdminConfig {

    private final String configuredPassword;

    public AdminConfig(@Value("${app.admin.password:}") String configuredPassword) {
        this.configuredPassword = configuredPassword;
    }

    public boolean isAdmin(String user, String password) {
        return StringUtils.hasText(configuredPassword)
                && "admin".equals(user)
                && configuredPassword.equals(password);
    }
}

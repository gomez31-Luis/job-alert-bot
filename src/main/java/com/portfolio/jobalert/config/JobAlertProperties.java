package com.portfolio.jobalert.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * Propiedades de configuración tipadas para el bot de alertas de empleo.
 */
@Validated
@Configuration
@ConfigurationProperties(prefix = "job-alert")
public class JobAlertProperties {

    @NotEmpty(message = "Debe configurarse al menos una palabra clave de seniority")
    private List<String> keywords = new ArrayList<>(List.of("junior", "trainee", "entry level", "jr"));

    @NotBlank(message = "La tecnología objetivo no puede estar vacía")
    private String technology = "java";

    private List<String> locations = new ArrayList<>(List.of(
            "mexico", "méxico", "latam", "latin america", "latinoamerica", "latinoamérica",
            "south america", "central america", "worldwide", "anywhere", "remote"
    ));

    @Valid
    @NotNull
    private Discord discord = new Discord();

    @Valid
    @NotNull
    private Apis apis = new Apis();

    @Valid
    @NotNull
    private Scheduler scheduler = new Scheduler();

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords != null ? keywords : new ArrayList<>();
    }

    public String getTechnology() {
        return technology;
    }

    public void setTechnology(String technology) {
        this.technology = technology;
    }

    public List<String> getLocations() {
        return locations;
    }

    public void setLocations(List<String> locations) {
        this.locations = locations != null ? locations : new ArrayList<>();
    }

    public Discord getDiscord() {
        return discord;
    }

    public void setDiscord(Discord discord) {
        this.discord = discord != null ? discord : new Discord();
    }

    public Apis getApis() {
        return apis;
    }

    public void setApis(Apis apis) {
        this.apis = apis != null ? apis : new Apis();
    }

    public Scheduler getScheduler() {
        return scheduler;
    }

    public void setScheduler(Scheduler scheduler) {
        this.scheduler = scheduler != null ? scheduler : new Scheduler();
    }

    public static class Discord {
        @NotBlank(message = "El webhook de Discord es obligatorio")
        private String webhookUrl;

        public String getWebhookUrl() {
            return webhookUrl;
        }

        public void setWebhookUrl(String webhookUrl) {
            this.webhookUrl = webhookUrl;
        }
    }

    public static class Apis {
        @Valid
        private Adzuna adzuna = new Adzuna();

        @Valid
        private Remotive remotive = new Remotive();

        public Adzuna getAdzuna() {
            return adzuna;
        }

        public void setAdzuna(Adzuna adzuna) {
            this.adzuna = adzuna != null ? adzuna : new Adzuna();
        }

        public Remotive getRemotive() {
            return remotive;
        }

        public void setRemotive(Remotive remotive) {
            this.remotive = remotive != null ? remotive : new Remotive();
        }
    }

    public static class Adzuna {
        private String appId;
        private String appKey;
        private String country = "es";

        public String getAppId() {
            return appId;
        }

        public void setAppId(String appId) {
            this.appId = appId;
        }

        public String getAppKey() {
            return appKey;
        }

        public void setAppKey(String appKey) {
            this.appKey = appKey;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }
    }

    public static class Remotive {
        @NotBlank(message = "La URL base de Remotive no puede estar vacía")
        private String baseUrl = "https://remotive.com/api/remote-jobs";
        private int limit = 50;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public int getLimit() {
            return limit;
        }

        public void setLimit(int limit) {
            this.limit = limit;
        }
    }

    public static class Scheduler {
        private boolean enabled = true;
        @NotBlank(message = "La expresión cron del scheduler no puede estar vacía")
        private String cron = "0 0 9,15 * * MON-FRI";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getCron() {
            return cron;
        }

        public void setCron(String cron) {
            this.cron = cron;
        }
    }
}

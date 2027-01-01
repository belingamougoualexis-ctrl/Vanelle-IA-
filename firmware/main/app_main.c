#include <stdio.h>
#include <string.h>

#include "esp_camera.h"
#include "esp_event.h"
#include "esp_http_server.h"
#include "esp_log.h"
#include "esp_netif.h"
#include "esp_wifi.h"
#include "nvs_flash.h"

static const char *TAG = "jarvis-glasses";
static bool camera_ready = false;

static esp_err_t health_handler(httpd_req_t *req)
{
    char body[128];
    snprintf(body, sizeof(body),
             "{\"device\":\"JARVIS-GLASSES\",\"camera_ready\":%s,\"sensor\":\"OV3660\"}",
             camera_ready ? "true" : "false");
    httpd_resp_set_type(req, "application/json");
    httpd_resp_set_hdr(req, "Cache-Control", "no-store");
    return httpd_resp_sendstr(req, body);
}

static esp_err_t capture_handler(httpd_req_t *req)
{
    if (!camera_ready) {
        httpd_resp_send_err(req, HTTPD_500_INTERNAL_SERVER_ERROR, "camera not ready");
        return ESP_FAIL;
    }

    camera_fb_t *frame = esp_camera_fb_get();
    if (frame == NULL) {
        httpd_resp_send_err(req, HTTPD_500_INTERNAL_SERVER_ERROR, "capture failed");
        return ESP_FAIL;
    }

    esp_err_t result;
    if (frame->format != PIXFORMAT_JPEG) {
        httpd_resp_send_err(req, HTTPD_500_INTERNAL_SERVER_ERROR, "JPEG required");
        result = ESP_FAIL;
    } else {
        httpd_resp_set_type(req, "image/jpeg");
        httpd_resp_set_hdr(req, "Cache-Control", "no-store");
        result = httpd_resp_send(req, (const char *)frame->buf, frame->len);
    }
    esp_camera_fb_return(frame);
    return result;
}

static esp_err_t start_http_server(void)
{
    httpd_config_t config = HTTPD_DEFAULT_CONFIG();
    config.server_port = 80;
    config.max_uri_handlers = 4;

    httpd_handle_t server = NULL;
    esp_err_t err = httpd_start(&server, &config);
    if (err != ESP_OK) return err;

    const httpd_uri_t health = {
        .uri = "/health", .method = HTTP_GET, .handler = health_handler, .user_ctx = NULL
    };
    const httpd_uri_t capture = {
        .uri = "/capture", .method = HTTP_GET, .handler = capture_handler, .user_ctx = NULL
    };
    ESP_ERROR_CHECK(httpd_register_uri_handler(server, &health));
    ESP_ERROR_CHECK(httpd_register_uri_handler(server, &capture));
    ESP_LOGI(TAG, "HTTP prêt sur 192.168.4.1");
    return ESP_OK;
}

static esp_err_t start_wifi_ap(void)
{
    if (strlen(CONFIG_JARVIS_AP_PASSWORD) < 8 ||
        strcmp(CONFIG_JARVIS_AP_PASSWORD, "change-this-now") == 0) {
        ESP_LOGE(TAG, "Change le mot de passe Wi-Fi dans menuconfig avant utilisation");
        return ESP_ERR_INVALID_ARG;
    }
    ESP_ERROR_CHECK(esp_netif_init());
    ESP_ERROR_CHECK(esp_event_loop_create_default());
    esp_netif_create_default_wifi_ap();

    wifi_init_config_t init = WIFI_INIT_CONFIG_DEFAULT();
    ESP_ERROR_CHECK(esp_wifi_init(&init));

    wifi_config_t wifi = { 0 };
    snprintf((char *)wifi.ap.ssid, sizeof(wifi.ap.ssid), "%s", CONFIG_JARVIS_AP_SSID);
    snprintf((char *)wifi.ap.password, sizeof(wifi.ap.password), "%s", CONFIG_JARVIS_AP_PASSWORD);
    wifi.ap.ssid_len = strlen(CONFIG_JARVIS_AP_SSID);
    wifi.ap.channel = 6;
    wifi.ap.max_connection = 1;
    wifi.ap.authmode = WIFI_AUTH_WPA2_PSK;
    wifi.ap.pmf_cfg.required = false;

    ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_AP));
    ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_AP, &wifi));
    ESP_ERROR_CHECK(esp_wifi_start());
    ESP_LOGI(TAG, "Point d'accès JARVIS démarré");
    return ESP_OK;
}

static esp_err_t start_camera(void)
{
    camera_config_t cfg = {
        .pin_pwdn = CONFIG_JARVIS_CAM_PIN_PWDN,
        .pin_reset = CONFIG_JARVIS_CAM_PIN_RESET,
        .pin_xclk = CONFIG_JARVIS_CAM_PIN_XCLK,
        .pin_sccb_sda = CONFIG_JARVIS_CAM_PIN_SIOD,
        .pin_sccb_scl = CONFIG_JARVIS_CAM_PIN_SIOC,
        .pin_d0 = CONFIG_JARVIS_CAM_PIN_D0,
        .pin_d1 = CONFIG_JARVIS_CAM_PIN_D1,
        .pin_d2 = CONFIG_JARVIS_CAM_PIN_D2,
        .pin_d3 = CONFIG_JARVIS_CAM_PIN_D3,
        .pin_d4 = CONFIG_JARVIS_CAM_PIN_D4,
        .pin_d5 = CONFIG_JARVIS_CAM_PIN_D5,
        .pin_d6 = CONFIG_JARVIS_CAM_PIN_D6,
        .pin_d7 = CONFIG_JARVIS_CAM_PIN_D7,
        .pin_vsync = CONFIG_JARVIS_CAM_PIN_VSYNC,
        .pin_href = CONFIG_JARVIS_CAM_PIN_HREF,
        .pin_pclk = CONFIG_JARVIS_CAM_PIN_PCLK,
        .xclk_freq_hz = 20000000,
        .ledc_timer = LEDC_TIMER_0,
        .ledc_channel = LEDC_CHANNEL_0,
        .pixel_format = PIXFORMAT_JPEG,
        .frame_size = FRAMESIZE_VGA,
        .jpeg_quality = 14,
        .fb_count = 1,
        .grab_mode = CAMERA_GRAB_WHEN_EMPTY,
        .fb_location = CAMERA_FB_IN_PSRAM
    };

    if (cfg.pin_xclk < 0 || cfg.pin_sccb_sda < 0 || cfg.pin_sccb_scl < 0 ||
        cfg.pin_d0 < 0 || cfg.pin_d1 < 0 || cfg.pin_d2 < 0 || cfg.pin_d3 < 0 ||
        cfg.pin_d4 < 0 || cfg.pin_d5 < 0 || cfg.pin_d6 < 0 || cfg.pin_d7 < 0 ||
        cfg.pin_vsync < 0 || cfg.pin_href < 0 || cfg.pin_pclk < 0) {
        ESP_LOGE(TAG, "Configure tous les GPIO caméra dans menuconfig");
        return ESP_ERR_INVALID_ARG;
    }

    esp_err_t err = esp_camera_init(&cfg);
    if (err != ESP_OK) {
        ESP_LOGE(TAG, "Initialisation caméra impossible : %s", esp_err_to_name(err));
        return err;
    }
    sensor_t *sensor = esp_camera_sensor_get();
    if (sensor != NULL) ESP_LOGI(TAG, "Capteur caméra PID=0x%04x", sensor->id.PID);
    camera_ready = true;
    return ESP_OK;
}

void app_main(void)
{
    esp_err_t nvs = nvs_flash_init();
    if (nvs == ESP_ERR_NVS_NO_FREE_PAGES || nvs == ESP_ERR_NVS_NEW_VERSION_FOUND) {
        ESP_ERROR_CHECK(nvs_flash_erase());
        nvs = nvs_flash_init();
    }
    ESP_ERROR_CHECK(nvs);
    ESP_ERROR_CHECK(start_wifi_ap());
    if (start_camera() != ESP_OK) {
        ESP_LOGW(TAG, "Caméra indisponible ; le point d'accès reste actif pour diagnostic");
    }
    ESP_ERROR_CHECK(start_http_server());
}

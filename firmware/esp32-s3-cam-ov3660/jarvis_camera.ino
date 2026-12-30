/* JARVIS camera firmware — Waveshare ESP32-S3-CAM-OVxxxx + OV3660
 * Android phone is the AI brain. Change AP password before use.
 */
#include "esp_camera.h"
#include <WiFi.h>
#include <WebServer.h>
static const char *AP_SSID="JARVIS-GLASSES";
static const char *AP_PASS="JarvisCam-8264";
static const char *BOUNDARY="jarvisframe";
WebServer server(80); WiFiServer streamServer(81);
static camera_config_t cameraConfig={
 .ledc_channel=LEDC_CHANNEL_0,.ledc_timer=LEDC_TIMER_0,
 .pin_d0=45,.pin_d1=47,.pin_d2=48,.pin_d3=46,.pin_d4=42,.pin_d5=40,.pin_d6=39,.pin_d7=21,
 .pin_xclk=38,.pin_pclk=41,.pin_vsync=17,.pin_href=18,.pin_sccb_sda=8,.pin_sccb_scl=7,
 .pin_pwdn=-1,.pin_reset=-1,.xclk_freq_hz=20000000,.pixel_format=PIXFORMAT_JPEG,
 .frame_size=FRAMESIZE_VGA,.jpeg_quality=12,.fb_count=2,.fb_location=CAMERA_FB_IN_PSRAM,
 .grab_mode=CAMERA_GRAB_LATEST
};
void handleStatus(){
 String j="{\"device\":\"JARVIS-GLASSES\",\"chip\":\"ESP32-S3\",\"camera\":\"OV3660\",\"wifi\":\"AP\",\"ip\":\"";
 j+=WiFi.softAPIP().toString(); j+="\",\"stream\":\"http://192.168.4.1:81/stream\",\"snapshot\":\"http://192.168.4.1/capture\",\"resolution\":\"VGA\",\"ready\":true}";
 server.send(200,"application/json",j);
}
void handleCapture(){
 camera_fb_t *fb=esp_camera_fb_get(); if(!fb){server.send(503,"text/plain","camera_frame_unavailable");return;}
 WiFiClient client=server.client();
 client.printf("HTTP/1.1 200 OK\\r\\nContent-Type: image/jpeg\\r\\nContent-Length: %u\\r\\nCache-Control: no-store\\r\\nConnection: close\\r\\n\\r\\n",fb->len);
 client.write(fb->buf,fb->len); esp_camera_fb_return(fb);
}
void streamLoop(){
 WiFiClient c=streamServer.available(); if(!c)return;
 String req=c.readStringUntil('\n'); while(c.connected()){String l=c.readStringUntil('\n');if(l=="\r"||l.length()==0)break;}
 if(req.indexOf("GET /stream")<0){c.println("HTTP/1.1 404 Not Found\r\nConnection: close\r\n");c.stop();return;}
 c.println("HTTP/1.1 200 OK"); c.println("Content-Type: multipart/x-mixed-replace; boundary="+String(BOUNDARY)); c.println("Cache-Control: no-store");c.println("Connection: close\r\n");
 while(c.connected()){camera_fb_t *fb=esp_camera_fb_get();if(!fb){delay(30);continue;}
 c.printf("--%s\r\nContent-Type: image/jpeg\r\nContent-Length: %u\r\n\r\n",BOUNDARY,fb->len);
 size_t n=c.write(fb->buf,fb->len);c.print("\r\n");esp_camera_fb_return(fb);if(!n)break;delay(60);}
 c.stop();
}
void setup(){
 Serial.begin(115200);if(!psramFound())Serial.println("WARNING: PSRAM not detected");
 esp_err_t e=esp_camera_init(&cameraConfig);if(e!=ESP_OK){Serial.printf("Camera init failed: 0x%x\n",e);while(true)delay(1000);}
 WiFi.mode(WIFI_AP);WiFi.softAP(AP_SSID,AP_PASS,6,false,1);
 Serial.printf("JARVIS AP %s IP %s\n",AP_SSID,WiFi.softAPIP().toString().c_str());
 server.on("/",[]{server.send(200,"text/plain","JARVIS camera. /api/status /capture port81 /stream");});
 server.on("/api/status",handleStatus);server.on("/capture",HTTP_GET,handleCapture);server.begin();streamServer.begin();
}
void loop(){server.handleClient();streamLoop();}

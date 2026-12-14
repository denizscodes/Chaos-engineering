package com.caraopt.dashboard.service;

import com.caraopt.common.dto.FaultConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChaosService {
    private static final Logger log = LoggerFactory.getLogger(ChaosService.class);

    private final RestTemplate restTemplate;

    @Value("${caraopt.payment-url:http://localhost:8004}")
    private String paymentUrl;

    @Value("${caraopt.inventory-url:http://localhost:8003}")
    private String inventoryUrl;

    private String activeFaultScenario = "F0 (Sağlıklı Temel)";
    private final Map<String, Object> faultDetails = new ConcurrentHashMap<>();

    public ChaosService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.faultDetails.put("scenario", "F0");
        this.faultDetails.put("description", "Normal operasyonel durum, hata enjeksiyonu yok.");
    }

    public synchronized Map<String, Object> injectFault(String scenario, Map<String, Object> params) {
        log.info("Kaos Enjeksiyonu tetiklendi: {}", scenario);
        resetFaults();

        FaultConfig config = new FaultConfig();
        switch (scenario.toUpperCase()) {
            case "F1":
                // F1: Tek ödeme kopyasını geçici arızaya zorlama
                config.setForceFailure(true);
                updatePaymentFault(config);
                activeFaultScenario = "F1: Tek Ödeme Kopyası Arızası";
                faultDetails.put("scenario", "F1");
                faultDetails.put("description", "Ödeme çağrıları başarısızlığa zorlandı. Saga telafi işlemi (Stok iadesi) devreye girmeli.");
                break;

            case "F2":
                // F2: Tüm ödeme kopyalarını durdurma (503 Service Unavailable)
                config.setServiceUnavailable(true);
                updatePaymentFault(config);
                activeFaultScenario = "F2: Tüm Ödeme Kopyaları Devre Dışı (503)";
                faultDetails.put("scenario", "F2");
                faultDetails.put("description", "Ödeme servisi tamamen kapalı. Siparişler PAYMENT_PENDING durumunda askıya alınmalı.");
                break;

            case "F3":
                // F3: Ağ gecikmesi (100, 300, 500ms)
                double delay = 0.5;
                if (params != null && params.containsKey("delay")) {
                    delay = Double.parseDouble(params.get("delay").toString());
                }
                config.setDelaySeconds(delay);
                updatePaymentFault(config);
                activeFaultScenario = "F3: Ağ Gecikmesi (" + (int)(delay * 1000) + "ms)";
                faultDetails.put("scenario", "F3");
                faultDetails.put("description", "Ödeme servisine " + (int)(delay * 1000) + "ms yapay gecikme enjekte edildi.");
                break;

            case "F4":
                // F4: Paket kaybı / Zaman aşımı (Timeout)
                config.setForceTimeout(true);
                updatePaymentFault(config);
                activeFaultScenario = "F4: Paket Kaybı / Zaman Aşımı (Timeout)";
                faultDetails.put("scenario", "F4");
                faultDetails.put("description", "Ağ zaman aşımı üretildi. Değişmez: Zaman aşımı tek başına başarı sayılmaz, sipariş asla CONFIRMED olamaz.");
                break;

            case "F5":
                // F5: CPU Çekişmesi / Yüksek Yük
                config.setDelaySeconds(0.3);
                updatePaymentFault(config);
                activeFaultScenario = "F5: CPU Çekişmesi ve Gecikme Sıçraması";
                faultDetails.put("scenario", "F5");
                faultDetails.put("description", "Yüksek yük ve kaynak çekişmesi simüle edildi.");
                break;

            case "F6":
                // F6: Veritabanı / Stok İzolasyonu
                activeFaultScenario = "F6: Stok Servisi İzolasyonu";
                faultDetails.put("scenario", "F6");
                faultDetails.put("description", "Stok erişimi kısıtlandı.");
                break;

            case "F7":
                // F7: Birleşik hata (Gecikme + Hata)
                config.setDelaySeconds(0.3);
                config.setForceFailure(true);
                updatePaymentFault(config);
                activeFaultScenario = "F7: Birleşik Hata (Gecikme + Hata)";
                faultDetails.put("scenario", "F7");
                faultDetails.put("description", "Eşzamanlı ağ gecikmesi ve arıza modu tetiklendi.");
                break;

            default:
                resetFaults();
                break;
        }

        return getStatus();
    }

    public synchronized void resetFaults() {
        try {
            FaultConfig resetConfig = new FaultConfig();
            resetConfig.setForceTimeout(false);
            resetConfig.setForceFailure(false);
            resetConfig.setDelaySeconds(0.0);
            resetConfig.setServiceUnavailable(false);
            updatePaymentFault(resetConfig);
        } catch (Exception e) {
            log.warn("Ödeme servisi reset uyarısı: {}", e.getMessage());
        }

        activeFaultScenario = "F0 (Sağlıklı Temel)";
        faultDetails.put("scenario", "F0");
        faultDetails.put("description", "Tüm arıza modları temizlendi, sistem sağlıklı baz çizgi durumunda.");
    }

    private void updatePaymentFault(FaultConfig config) {
        try {
            restTemplate.postForEntity(paymentUrl + "/fault-config", config, Map.class);
        } catch (Exception e) {
            log.warn("Payment fault-config güncellenemedi: {}", e.getMessage());
        }
    }

    public Map<String, Object> getStatus() {
        return Map.of(
                "active_scenario", activeFaultScenario,
                "details", faultDetails
        );
    }
}

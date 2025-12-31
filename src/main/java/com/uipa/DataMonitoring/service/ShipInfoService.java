package com.uipa.DataMonitoring.service;

import com.uipa.DataMonitoring.model.ShipInfo;
import com.uipa.DataMonitoring.repository.ShipInfoRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShipInfoService {

    private final ShipInfoRepository shipInfoRepository;

    // 메모리 캐시: DB 접근 최소화
    private final Map<String, ShipInfo> mapShipCache = new ConcurrentHashMap<>();

    // 서버 시작 시 DB 내용을 메모리로 로드
    @PostConstruct
    public void init() {
        refreshCacheFromDb();
    }

    // 1. 선박 존재 여부 확인 및 등록 (MqttService에서 호출)
    public void updateShipActivity(String strShipId, LocalDateTime dtActivityTime) {
        ShipInfo info = mapShipCache.get(strShipId);

        if (info == null) {
            // 캐시에 없으면 새로 생성 (DB 저장은 스케줄러가 담당하거나 즉시 저장)
            // 초기 이름과 IMO는 shipId(CallSign)로 임시 설정하거나 파싱 규칙 적용
            info = ShipInfo.builder()
                    .shipId(strShipId)
                    .shipName(parseNameFromId(strShipId)) // 임시 규칙
                    .shipImo("-")
                    .lastActiveTime(dtActivityTime)
                    .build();

            // 새 선박은 즉시 DB에 넣어서 영속성 보장 (동시성 이슈 방지)
            try {
                shipInfoRepository.save(info);
                mapShipCache.put(strShipId, info);
            } catch (Exception e) {
                // 이미 존재할 경우 무시 (혹은 재조회)
            }
        } else {
            // 서버 재시작 시 과거 로그를 읽을 때 현재 시간으로 덮어씌워지는 것을 방지
            if (info.getLastActiveTime() == null || dtActivityTime.isAfter(info.getLastActiveTime())) {
                info.setLastActiveTime(dtActivityTime);
            }
        }
    }

    // CallSign으로 이름 추측하는 로직 (기존 프론트 로직 이관)
    private String parseNameFromId(String strId) {
        if (strId.startsWith("A") && strId.length() > 1) {
            // 예: A001 -> Test001
            return "Test" + strId.substring(1);
        }

        return strId;
    }

    public ShipInfo getShipInfo(String strShipId) {
        return mapShipCache.get(strShipId);
    }

    public List<ShipInfo> getAllShips() {
        return mapShipCache.values().stream().collect(Collectors.toList());
    }

    /**
     * [스케줄러] 30초마다 실행
     * 1. 메모리의 최신 '접속 시간'을 DB에 반영 (Flush)
     * 2. DB에서 변경된 '선박명/IMO'를 메모리에 반영 (Refresh)
     */
    @Scheduled(fixedRate = 30000)
    @Transactional
    public void syncDatabase() {
        // 1. DB -> Memory (관리자가 DB에서 이름/IMO 수정했을 수 있음)
        List<ShipInfo> lstDbList = shipInfoRepository.findAll();

        for (ShipInfo dbShip : lstDbList) {
            ShipInfo cachedShip = mapShipCache.get(dbShip.getShipId());

            if (cachedShip == null) {
                mapShipCache.put(dbShip.getShipId(), dbShip);
            } else {
                // 이름과 IMO는 DB가 Master
                cachedShip.setShipName(dbShip.getShipName());
                cachedShip.setShipImo(dbShip.getShipImo());

                // 시간은 메모리가 더 최신일 수 있음 (비교 후 갱신)
                if (dbShip.getLastActiveTime() != null &&
                        (cachedShip.getLastActiveTime() == null
                                || dbShip.getLastActiveTime().isAfter(cachedShip.getLastActiveTime()))) {
                    cachedShip.setLastActiveTime(dbShip.getLastActiveTime());
                }
            }
        }

        // 2. Memory -> DB (최신 접속 시간 반영)
        // JPA의 Dirty Checking을 이용하거나 saveAll 사용
        shipInfoRepository.saveAll(mapShipCache.values());

        System.out.println("[Sync] 선박 정보 동기화 완료 (Total: " + mapShipCache.size() + ")");
    }

    // 강제 Refresh (필요시 호출)
    public void refreshCacheFromDb() {
        List<ShipInfo> list = shipInfoRepository.findAll();

        for (ShipInfo info : list) {
            mapShipCache.put(info.getShipId(), info);
        }
    }
}
package com.uipa.DataMonitoring.mqtt;

import lombok.RequiredArgsConstructor;
import org.apache.commons.io.input.Tailer;
import org.apache.commons.io.input.TailerListenerAdapter;
import org.eclipse.paho.client.mqttv3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.uipa.DataMonitoring.service.DataSaveService;
import com.uipa.DataMonitoring.service.ShipInfoService;

import jakarta.annotation.PreDestroy;
import jakarta.annotation.PostConstruct;

import javax.net.ssl.*;
import java.io.File;
import java.io.InputStream;
import java.security.KeyStore;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
public class MqttService {

    private IMqttClient client;
    private final SimpMessagingTemplate messagingTemplate;
    private final DataSaveService dataSaveService;
    private final ShipInfoService shipInfoService;
    private final DateTimeFormatter logTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Value("${spring.mqtt.url}")
    private String strBrokerUrl;

    @Value("${spring.mqtt.username}")
    private String strUsername;

    @Value("${spring.mqtt.password}")
    private String strPassword;

    @Value("${spring.mqtt.ca-store}")
    private String strCaStorePath;

    @Value("${spring.mqtt.client-store}")
    private String strClientStorePath;

    @Value("${spring.mqtt.ssl-password}")
    private String strSslPassword;

    @Value("${spring.mqtt.log-path}")
    private String strLogPath;

    private Thread tailerThread;

    private volatile boolean bConnected = false;

    private static final String CLIENT_ID = "OWS_MQTT_Client";

    // 로그 관련
    private final Map<String, Integer> mapLogRealDataCount = new ConcurrentHashMap<>();
    private final Map<String, Integer> mapLogLoggerDataCount = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, List<MqttLineLog>> mapLogEntries = new ConcurrentHashMap<>();

    // 선박별 마지막 수신 시간을 저장
    private final Map<String, LocalDateTime> mapLastReceivedTime = new ConcurrentHashMap<>();

    private Tailer tailer;

    public boolean isConnected() {
        return client != null && client.isConnected() && bConnected;
    }

    @PostConstruct
    public void init() {
        new Thread(() -> {
            try {
                connect();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "mqtt-connect-thread").start();
    }

    // MQTT 연결
    public void connect() throws Exception {

        client = new MqttClient(strBrokerUrl, CLIENT_ID);
        System.out.println("brokerUrl = " + strBrokerUrl);

        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(false);
        options.setUserName(strUsername);
        options.setPassword(strPassword.toCharArray());
        options.setKeepAliveInterval(120);
        options.setConnectionTimeout(60);
        options.setAutomaticReconnect(true);

        options.setSocketFactory(getSocketFactory(strCaStorePath, strClientStorePath, strSslPassword));

        client.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                bConnected = true;
                messagingTemplate.convertAndSend("/topic/mqttStatus", "Connected");
                System.out.println("연결됨. 재연결 시도? " + reconnect);
            }

            @Override
            public void connectionLost(Throwable cause) {
                bConnected = false;
                messagingTemplate.convertAndSend("/topic/mqttStatus", "Disconnected");
                System.out.println("연결 끊김: " + cause);
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                //
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                //
            }
        });

        client.connect(options);
        bConnected = true;
        messagingTemplate.convertAndSend("/topic/mqttStatus", "Connected");

        client.subscribe("Ship/+/Vessel/RealData/DataSet");
        client.subscribe("Ship/+/Vessel/LoggerData/DataSet");
    }

    @PostConstruct
    public void startLogTailer() {
        File logFile = new File(strLogPath);

        if (!logFile.exists()) {
            System.out.println("Mosquitto 로그 파일 없음: " + strLogPath);
            return;
        }

        // Tailer 설정
        TailerListenerAdapter listener = new TailerListenerAdapter() {
            @Override
            public void handle(String line) {
                parseLogLine(line);
            }

            @Override
            public void fileNotFound() {
                System.out.println("로그 파일 찾을 수 없음: " + strLogPath);
            }

            @Override
            public void fileRotated() {
                System.out.println("로그 로테이션 발생!");

                // 현재 메모리에 있는 모든 로그를 DB에 저장 요청
                try {
                    dataSaveService.saveMqttLogs(new ConcurrentHashMap<>(mapLogEntries));
                } catch (Exception e) {
                    System.err.println("로테이션 중 DB 저장 실패: " + e.getMessage());
                    e.printStackTrace();
                }

                // 메모리 초기화
                System.out.println("DB 저장 시도 완료. 메모리를 초기화합니다.");
                clearAllLogEntries();
            }

            @Override
            public void handle(Exception ex) {
                ex.printStackTrace();
            }
        };

        // 기존 로그 전체 읽기
        try {
            List<String> lstLines = java.nio.file.Files.readAllLines(logFile.toPath());

            for (String strLine : lstLines) {
                parseLogLine(strLine);
            }
            System.out.println("기존 로그 읽기 완료: " + lstLines.size() + " 라인");

            // 읽기 완료 후 빈틈 채우기 실행
            fillMissingDataGaps();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Tailer 실행
        tailer = Tailer.builder()
                .setFile(logFile)
                .setTailerListener(listener)
                .setDelayDuration(java.time.Duration.ofMillis(1000))
                .setTailFromEnd(true)
                .setReOpen(true)
                .get();

        tailerThread = new Thread(tailer, "mosquitto-log-tailer");
        tailerThread.setDaemon(true);
        tailerThread.start();

        System.out.println("Tailer 시작: " + strLogPath);
    }

    @PreDestroy
    public void shutdown() {
        try {
            if (tailerThread != null && tailerThread.isAlive()) {
                tailerThread.interrupt();
                System.out.println("Tailer interrupt 요청");
            }

            if (client != null && client.isConnected()) {
                client.disconnect();
            }
            if (client != null)
                client.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final Set<String> processedLines = ConcurrentHashMap.newKeySet();

    private void parseLogLine(String strLine) {
        if (!strLine.contains("Received PUBLISH") || !processedLines.add(strLine)) {
            return;
        }

        try {
            System.out.println("[DEBUG] line = " + strLine);

            String strLogTimestamp = strLine.split(" ")[0];
            String strTopic = strLine.split(" ")[9];
            String[] strParts = strTopic.split("/");

            if (strParts.length >= 4) {
                String strShipId = strParts[1];
                String strDataType = strParts[3];
                int nReal = strDataType.equalsIgnoreCase("RealData") ? 1 : 0;
                int nLogger = strDataType.equalsIgnoreCase("LoggerData") ? 1 : 0;

                // 로그의 타임스탬프 파싱
                LocalDateTime dtLogTime;
                try {
                    // 끝에 붙은 콜론(:) 제거
                    String cleanTimestamp = strLogTimestamp.endsWith(":")
                            ? strLogTimestamp.substring(0, strLogTimestamp.length() - 1)
                            : strLogTimestamp;

                    // 파싱 (로그 파일이 UTC라면 이 객체도 UTC 값을 가짐)
                    dtLogTime = LocalDateTime.parse(cleanTimestamp, logTimeFormatter);
                } catch (Exception e) {
                    // 파싱 실패 시 현재 UTC 시간 사용
                    dtLogTime = LocalDateTime.now(ZoneId.of("UTC"));
                    System.err.println("시간 파싱 실패, UTC 현재 시간 사용: " + strLogTimestamp);
                }

                // 선박 활동 상태 업데이트 (시간 갱신 및 신규 등록)
                if (nReal == 1 || nLogger == 1) {
                    // DB(캐시) 서비스에 "이 배 살아있다"고 알림
                    shipInfoService.updateShipActivity(strShipId, dtLogTime);

                    // 마지막 수신 시간(누락 감지용) 갱신
                    mapLastReceivedTime.put(strShipId, dtLogTime);
                }

                mapLastReceivedTime.put(strShipId, dtLogTime);

                mapLogRealDataCount.merge(strShipId, nReal, Integer::sum);
                mapLogLoggerDataCount.merge(strShipId, nLogger, Integer::sum);

                mapLogEntries.computeIfAbsent(strShipId, k -> new ArrayList<>())
                        .add(new MqttLineLog(strLogTimestamp, nReal, nLogger));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 누락 감지 스케줄러 (1분마다 실행)
    @Scheduled(fixedRate = 60000)
    public void checkMissingData() {
        LocalDateTime dtNow = LocalDateTime.now(ZoneId.of("UTC"));

        // 등록된 모든 선박(또는 관리 대상 선박)에 대해 검사
        mapLastReceivedTime.forEach((shipId, lastTime) -> {

            // 마지막 수신 시간과 현재 시간 차이 계산 (분 단위)
            long lDiffMinutes = ChronoUnit.MINUTES.between(lastTime, dtNow);

            // 1분 이상 차이나면 '누락'으로 판단
            if (lDiffMinutes >= 1) {
                System.out.println("[누락 감지] " + shipId + " 선박 데이터 미수신 (" + lDiffMinutes + "분 경과)");

                // 누락 로그 메모리에 추가
                mapLogEntries.computeIfAbsent(shipId, k -> new ArrayList<>())
                        .add(new MqttLineLog(
                                dtNow.toString(),
                                2,
                                2));
            }
        });
    }

    // 로딩된 로그 사이의 빈틈(1분 이상)을 찾아 누락 데이터 추가
    private void fillMissingDataGaps() {
        System.out.println("과거 로그 누락 데이터 보정 시작...");

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss:");
        LocalDateTime dtNow = LocalDateTime.now(ZoneId.of("UTC")); // UTC 기준

        mapLogEntries.forEach((shipId, logs) -> {
            if (logs.isEmpty()) {
                return;
            }

            // 1. 시간순 정렬 (필수)
            logs.sort(Comparator.comparing(MqttLineLog::getLogTimeStamp));

            List<MqttLineLog> lstMissingLogs = new ArrayList<>();

            // 1.1. 하루 시작(00:00) ~ 첫 로그 사이의 공백 채우기
            try {
                MqttLineLog firstLog = logs.get(0);
                LocalDateTime dtFirst = LocalDateTime.parse(firstLog.getLogTimeStamp(), formatter);

                // 첫 로그 날짜의 00시 00분 00초 구하기
                LocalDateTime dtStartOfDay = dtFirst.toLocalDate().atStartOfDay();

                // 00:00 부터 첫 로그 시간까지 몇 분 차이인지 계산
                long lDiffFromStart = ChronoUnit.MINUTES.between(dtStartOfDay, dtFirst);

                // 차이가 1분 이상이면 (예: 00:10에 첫 데이터면 10분 차이)
                if (lDiffFromStart > 0) {
                    for (long j = 0; j < lDiffFromStart; j++) {
                        LocalDateTime dtMissingTime = dtStartOfDay.plusMinutes(j);
                        // 2, 2 (누락) 데이터 추가
                        lstMissingLogs.add(new MqttLineLog(
                                dtMissingTime.format(formatter), 2, 2));
                    }
                }
            } catch (Exception e) {
                // 파싱 에러 무시 혹은 로그 출력
                System.err.println("첫 데이터 공백 채우기 중 에러: " + e.getMessage());
            }

            // 2. 로그 사이의 간격 검사
            for (int i = 0; i < logs.size() - 1; i++) {
                try {
                    LocalDateTime dtCurrent = LocalDateTime.parse(logs.get(i).getLogTimeStamp(), formatter);
                    LocalDateTime dtNext = LocalDateTime.parse(logs.get(i + 1).getLogTimeStamp(), formatter);

                    // 차이가 2분 이상이면 (1분 간격이어야 하므로 2분 이상이면 중간에 하나 빈 것)
                    long lDiffMinutes = ChronoUnit.MINUTES.between(dtCurrent, dtNext);

                    if (lDiffMinutes > 1) {
                        // 빈 시간만큼 루프 돌며 누락 데이터 생성
                        for (long j = 1; j < lDiffMinutes; j++) {
                            LocalDateTime dtMissingTime = dtCurrent.plusMinutes(j);
                            lstMissingLogs.add(new MqttLineLog(
                                    dtMissingTime.format(formatter), 2, 2));
                        }
                    }
                } catch (Exception e) {
                    // 파싱 에러 무시
                }
            }

            // 3. 마지막 로그 ~ 현재 시간 사이의 간격 검사 (서버 켜기 직전까지의 누락)
            try {
                MqttLineLog lastLog = logs.get(logs.size() - 1);
                LocalDateTime dtLastTime = LocalDateTime.parse(lastLog.getLogTimeStamp(), formatter);

                // mapLastReceivedTime 업데이트 (스케줄러가 이어서 감시하도록)
                mapLastReceivedTime.put(shipId, dtLastTime);

                long lDiffToNow = ChronoUnit.MINUTES.between(dtLastTime, dtNow);

                if (lDiffToNow > 1) {
                    for (long i = 1; i < lDiffToNow; i++) {
                        LocalDateTime missingTime = dtLastTime.plusMinutes(i);
                        lstMissingLogs.add(new MqttLineLog(
                                missingTime.format(formatter), 2, 2));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // 4. 생성된 누락 로그를 원본 리스트에 추가하고 다시 정렬
            if (!lstMissingLogs.isEmpty()) {
                logs.addAll(lstMissingLogs);
                logs.sort(Comparator.comparing(MqttLineLog::getLogTimeStamp));

                System.out.println(">> " + shipId + ": " + lstMissingLogs.size() + "건의 누락 데이터 복원됨");
            }
        });
    }

    public int getLogRealDataCount(String strShipId) {
        return mapLogRealDataCount.getOrDefault(strShipId, 0);
    }

    public int getLogLoggerDataCount(String strShipId) {
        return mapLogLoggerDataCount.getOrDefault(strShipId, 0);
    }

    public List<MqttLineLog> getLogEntries(String strShipId) {
        return mapLogEntries.getOrDefault(strShipId, Collections.emptyList());
    }

    public Map<String, List<MqttLineLog>> getAllLogEntries() {
        return mapLogEntries;
    }

    // getters
    public Map<String, Integer> getRealDataAll() {
        return mapLogRealDataCount;
    }

    public Map<String, Integer> getLoggerDataAll() {
        return mapLogLoggerDataCount;
    }

    private SSLSocketFactory getSocketFactory(String caJksPath, String clientP12Path, String password)
            throws Exception {
        InputStream caInput = getClass().getClassLoader().getResourceAsStream(caJksPath);
        KeyStore caKeyStore = KeyStore.getInstance("JKS");
        caKeyStore.load(caInput, password.toCharArray());

        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(caKeyStore);

        InputStream clientInput = getClass().getClassLoader().getResourceAsStream(clientP12Path);
        KeyStore clientKeyStore = KeyStore.getInstance("PKCS12");
        clientKeyStore.load(clientInput, password.toCharArray());

        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(clientKeyStore, password.toCharArray());

        SSLContext context = SSLContext.getInstance("TLSv1.2");
        context.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);

        return context.getSocketFactory();
    }

    public void clearAllLogEntries() {
        // 상세 로그 초기화
        this.mapLogEntries.clear();
        this.mapLogRealDataCount.clear();
        this.mapLogLoggerDataCount.clear();
        this.processedLines.clear();
    }
}

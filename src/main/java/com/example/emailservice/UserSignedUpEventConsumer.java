package com.example.emailservice;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

// kafka 로 부터 메시지를 받아서 처리할 consumer
@Service
public class UserSignedUpEventConsumer {

    private final EmailLogRepository emailLogRepository;

    public UserSignedUpEventConsumer(EmailLogRepository emailLogRepository) {
        this.emailLogRepository = emailLogRepository;
    }

    @KafkaListener(
            topics = "user.signed-up",
            groupId =  "email-service", // 컨슈머 그룹명
            concurrency = "3" // 파티션 3개로 병렬 처리
    )
    @RetryableTopic( // 재시도 정책 설정
            attempts = "5", // 5번까지 재시도
            backoff = @Backoff(delay = 1000, multiplier = 2), // 재시도별 1초 -> 2초 -> 4초 -> 8초 등으로 재시도 간격 설정
            dltTopicSuffix = ".dlt" // dlt 에 해당하는 토픽명 ( "기존토픽명.dlt" 로 해주었다. )
    )
    public void consume(String message) throws InterruptedException {

        // 1) kafka 로 부터 받아온 메시지를 객체로 변환 후 해당 정보 기반으로 이메일 발송
        UserSignedUpEvent userSignedUpEvent = UserSignedUpEvent.fromJson(message);

        // ===== 이메일 발송 =====
        // ... 생략 ...
        String receiverEmail = userSignedUpEvent.getEmail();
        String subject = userSignedUpEvent.getName() + "님, 회원 가입을 축하합니다.";
        // 메일 발송에 3초 걸린다고 가정
        Thread.sleep(3000);
        System.out.println("이메일 발송 완료");
        
        // 2) 이메일 발송 정보 DB 저장
        EmailLog emailLog = new EmailLog(
                userSignedUpEvent.getUserId(),
                receiverEmail,
                subject
        );
        emailLogRepository.save(emailLog);
    }
}

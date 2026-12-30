# 진도 기록

> PC를 바꾸면 Claude 세션이 이어지지 않기 때문에, 수업 내용을 여기에 남긴다.
> 새 세션에서는 `docs/CURRICULUM.md`와 이 파일을 먼저 읽고 이어서 진행한다.

## 현재 위치

- **진행 중**: Stage 6. Consumer 신뢰성 & 에러 처리 (④ 문제 풀이 — 문제 출제, 2026-12-30)
- **구성**: Part A = 재시도·DLT·역직렬화 실패 / Part B = 멱등 컨슈머(eventId + MySQL 유니크 키)·`max.poll.interval.ms`
- **다음 할 일**: Stage 6 문제 Q2~Q4 답변 → 채점
- **Stage 6 문제 (Q1 채점 완료, Q2~Q4 미제출)**
  - Q1 채점(2026-12-30) ○○○: 호출 1번 / 두 테이블 그대로 / DLT 안 감 모두 정답. 브로커 확인: 책갈피 9→8→9, 중복 로그와 같은 초에 커밋(재시도 없음), DLT 개수 변화 없음. 용어 정리: 막아 준 "KEY"는 메시지 key(A-1)가 아니라 **eventId 유니크 키**
  - Q2 🔍 API로 orderId 없는 주문 `{"quantity":2}` → 리스너 로그·결제 줄 수·DLT → 무엇이 문제이고 어떻게 고칠까
  - Q3 💬 (a) 중복 예외를 `@Transactional` 메서드 안에서 잡으면? (b) `stage6_processed_event`의 PK를 자동 증가 대신 `@Id String eventId`로 하고 `save()`하면?
  - Q4 💬 DLT에 결제 메시지 100건(버그 때문 95건, 깨진 JSON 5건) → 버그 수정 후 재처리 설계
  - 선생용 ⚠️ 스포일러: Q2는 `order_id` NOT NULL 위반도 `DataIntegrityViolationException`이라 "중복 건너뜀"으로 유실됨(복사본에서 확인). 저장 전 검증 + 유니크 위반인지 구분
- **B-2 수정·결제 복구 확인 (2026-12-30)**: PK `id`, `@Transactional`, 리스너 catch 모두 ○. 책갈피 9→8→9, DLT 추가 없음, 두 테이블 1줄씩 증가(학생 확인) = 유실됐던 `5b87361a-…` 복구 성공
- **Part B 과제 내용**
  - B-1: 테이블 2개(`stage6_payment`, `stage6_processed_event` — event_id UNIQUE NOT NULL) + 엔티티/리포지토리. 먼저 **중복 방지 없이** 결제만 저장 → 같은 eventId를 콘솔로 2번 보내 결제 2줄 확인
  - B-2: 서비스 `@Transactional` 하나에서 처리 기록 저장 → 결제 저장. `DataIntegrityViolationException`은 **리스너에서** 잡아 "중복 건너뜀" 로그. eventId null이면 `IllegalArgumentException`
  - B-3: 🔮 앱 끄고 P0 책갈피를 `--shift-by -1`로 되돌려 진짜 재배달 만들기
  - B-4: 🔮 리스너에 `max.poll.interval.ms=10000`, orderId `slow`면 저장 후 15초 sleep → 호출 횟수·결제 줄 수
- **Part B 1차 채점 (2026-12-30)**
  - B-1 ○ dup-1 결제 2줄 확인
  - B-2 △ 유니크 키로 중복 결제는 막음. 🔴 ① 엔티티 PK 필드가 `key`인데 테이블 컬럼은 `id` → `findByEventId` SELECT가 실패 ② 서비스에 `@Transactional` 없음 → 처리 기록만 저장되고 결제는 없는 상태로 남음 ③ 리스너에서 `DataIntegrityViolationException`을 안 잡음 → 중복이 3번 재시도 후 DLT로
  - ①+② 때문에 **새 결제가 유실됨**: API로 보낸 `5b87361a-…`(P0 offset 8)가 DLT로 감. 선생 재현(H2 + MySQL 방언): 1번째 호출 SELECT 실패 → processed=1, payment=0 → 2·3번째는 "중복" 예외 → DLT. ①·②를 고친 버전은 processed=1, payment=1. ⚠️ ③만 고치면 이 유실이 "중복 건너뜀" 로그로 숨겨짐
  - ⚪ `stage6PaymentRepository.findByEventId` 확인은 불필요(판정은 유니크 키), 결제가 2줄인 dup-1에서는 Optional 조회 자체가 예외. 로그용 `@ToString`
  - B-3 △ 재배달 자체는 확인됨(DLT P0 offset 3·4에 같은 이벤트, 앱 재시작 직후). "DLT 리스너는 DB에 저장 안 함" ○. 기대 결과: 리스너 1번 호출 → 중복 건너뜀, 결제 1줄, DLT로 안 감
  - B-4 해설로 대체(실험 안 함)
- **선생 사전 검증 (2026-12-30, 복사본 + 임베디드 브로커 + H2 메모리 DB) ⚠️ 스포일러**
  - 자동 증가 id + event_id 유니크 + 리스너에서 catch → 2번 와도 결제 1줄
  - eventId를 `@Id`로 쓰고 `save()` → 예외 없이 결제 2줄(직접 정한 id는 merge로 동작: 조회 후 있으면 그대로 통과)
  - `@Transactional` 안에서 catch → `UnexpectedRollbackException`(이미 rollback-only) → 재시도 3번 후 DLT
  - poll 간격 초과: 하트비트 스레드가 그룹 탈퇴 → 처리 끝나도 커밋 실패 → 재배달. 멱등이면 2번째에 바로 건너뛰고 끝(결제 1줄), 아니면 끝없이 반복(약 34초에 결제 3줄)
- **Part A 과제 내용 (완료)**
  - 과제 1: `stage6-orders`(P3, RF3, min.insync 2) + `stage6-orders-dlt`(**P3**, RF3), 이벤트 `Stage6OrderEvent(eventId, orderId, quantity)`, JSON Producer + `POST /stage6/orders`(eventId는 UUID)
  - 과제 2: 전용 컨테이너 팩토리 — `DefaultErrorHandler(DeadLetterPublishingRecoverer(JSON 템플릿 1개), FixedBackOff(1000, 2))` + `addNotRetryableExceptions(IllegalArgumentException)`. 리스너(group `stage6-order-group`): `ErrorHandlingDeserializer` + delegate `JacksonJsonDeserializer` + trusted packages + `spring.json.value.default.type`. orderId가 `fail`로 시작 → `IllegalStateException`, quantity ≤ 0 → `IllegalArgumentException`
  - 과제 3: DLT 리스너(group `stage6-dlt-group`, String) — value + 헤더 `kafka_dlt-exception-cause-fqcn`(문자열), `kafka_dlt-original-offset`(8바이트 long → `ByteBuffer.wrap(..).getLong()`) 로그
  - 과제 4: 🔮 표 — 정상 / `fail-1` / quantity 0 / 콘솔로 깨진 JSON(`"quantity":"three"`) + 그 뒤 정상 1건: 호출 횟수·간격·DLT 여부·DLT value
- **과제 1·2 중간 리뷰 (2026-12-16, 커밋 b160932)**: 토픽 2개(DLT도 P3) ○, Producer(Stage 4 방식 덮어쓰기 + key=orderId + 실패 로그에 ex) ○, `FixedBackOff(1000L, 2L)` + `addNotRetryableExceptions` ○, `ErrorHandlingDeserializer` 설정 ○
  - 🔴 리스너에 `containerFactory` 지정 없음 → 기본 팩토리(Stage 3의 10번 시도 후 건너뛰기)를 씀, 만든 에러 핸들러·DLT가 동작 안 함
  - 🔴 DLPR에 주입받은 `KafkaTemplate`은 Spring Boot 기본 템플릿 = yaml의 **StringSerializer**(제네릭 `<String, Stage6OrderEvent>`는 컴파일러용일 뿐) → 선생 재현: `SerializationException: Can't convert value of class ...Event to ... StringSerializer` → `Dead-letter publication ... failed` → **DLT 발행 실패 시 그 레코드를 다시 재시도** → 3번 시도·발행 실패를 끝없이 반복, 뒤 메시지 전부 막힘(25초 동안 30회 호출). JSON 직렬화 템플릿을 직접 만들어 넘겨야 함
  - 🟡 `spring.json.trusted.packages=*` → 아무 클래스나 역직렬화 허용, `com.kafkastudy.*`로 ⚪ `Stage6OrderDto`의 eventId는 서버가 만들므로 불필요. 검증 추가 시 quantity에 `@Positive`는 넣지 말 것(0 실험 필요) ⚪ 미사용 import(`OrderCreatedEvent`, `RequiredArgsConstructor`, `NoArgsConstructor`) ⚪ quantity가 `Integer`라 null이면 `<= 0` 비교에서 NPE(재시도 대상)
- **과제 3·4 채점 (2026-12-21)**: 중간 리뷰 🔴 2개(containerFactory 연결, JSON 템플릿)·trusted packages·DTO 수정 ○, 과제 3 DLT 리스너(원인 예외·원래 offset) ○. ⚪ 미사용 import(`OrderCreatedEvent`, `RequiredArgsConstructor`) 남음
  - 과제 4 (브로커의 원본 → DLT 기록 시각 차이로 확인): ① 정상 ○ / ② `fail-1` ✗ "재시도 없이 바로" → 실제 **2.57초** 후 DLT = 1초 간격 2번 재시도(총 3번 호출) / ③ quantity 0 ✗ "1초 간격 재시도" → 실제 **0.03초** 후 DLT = 재시도 없음. **②와 ③을 서로 바꿔 이해**, 결과도 "맞는 것 같다"고 넘어감 → 로그 줄 수를 세는 습관 필요 / ④ 깨진 JSON △ 안 막힌다 ○, "재시도한다" ✗(역직렬화 예외는 기본 재시도 제외, 리스너 호출 0번)
  - ④의 "이어서 정상 1건"은 API가 아니라 콘솔에 입력됨 → 첫 `:`에서 잘려 key=`{"orderId"`, value=`"A-9","quantity":1}`인 깨진 메시지로 P2에 들어가 역시 DLT행 → 같은 파티션의 뒤 메시지 처리는 아직 직접 확인 못 함(전 파티션 LAG 0)
  - ④-b 미답변: DLT value가 base64 문자열(`"eyJldmVudElk..."`)로 저장됨
- **마무리 3개 확인 (2026-12-22)** — 학생 코드(커밋 d2f4822)를 복사본 + 임베디드 브로커로 실행
  - DLT 템플릿을 타입별 `LinkedHashMap`(`byte[]` → `ByteArraySerializer`, `Object` → JSON)으로 수정 ○ → 깨진 JSON이 **원문 그대로** DLT에 저장됨
  - 리스너 호출 횟수: `fail-1` **3번**(약 1초 간격), quantity 0 **1번**, 깨진 JSON **0번**, 그 뒤 같은 파티션의 정상 메시지는 처리됨 ○
  - 실제 클러스터에서도 깨진 메시지(P1 offset 1) 뒤의 정상 메시지(offset 2)가 처리되고 LAG 0. 단 수정 코드로 보낸 메시지는 아직 없음(DLT에는 수정 전 base64 값만 있음) → 앱 켤 때 깨진 메시지 1건으로 확인 권장
  - 관찰: `fail-1`(P0)이 1초 쉬는 동안 **P1의 A-2도 기다림** = 블로킹 재시도는 같은 컨슈머 스레드의 다른 파티션까지 늦춤 → `@RetryableTopic`(논블로킹 재시도)의 필요성
- **선생 사전 검증 (2026-12-15, 복사본 + 임베디드 브로커)**: spring-kafka 4.1.2 기본 DLT 이름 = `원래토픽-dlt`(3.x의 `.DLT` 아님), **같은 파티션 번호**로 보냄. FixedBackOff(1000, 2) → 총 3번 호출(약 1초 간격) 후 DLT. 재시도 제외 예외는 1번 호출 후 바로 DLT. 깨진 JSON은 리스너 호출 없이 바로 DLT, 뒤 메시지 정상 처리(무한 루프 해결). DLT 템플릿이 JSON 하나뿐이면 깨진 메시지 value가 **base64 문자열**로 저장됨(`"eyJldmVudElk..."`) → `Map<Class<?>, KafkaOperations>`로 `byte[]`는 `ByteArraySerializer` 템플릿에 맡기면 원문 그대로. 헤더 `__TypeId__` 없는 메시지는 `spring.json.value.default.type`으로 처리됨

---

## Stage 5. 클러스터 & Producer 신뢰성 — ✅ 완료 (2026-12-15)

**복습 과제 채점 (2026-12-15)**

| # | 과제 | 결과 | 피드백 |
|---|---|---|---|
| R1 | 코드 마무리 | ○ | 팩토리를 리스트로 들고 있다가 `@PreDestroy`에서 직접 `destroy()` → 동작함(선생 제안과 다른 방법이지만 OK). 실패 로그에 예외 객체 전달 ○. 컴파일 확인. ⚪ 이제 `KafkaTemplate::destroy`는 중복, 미사용 `producerRecord`·컨트롤러 미사용 import 남음 |
| R2-1 | kafka3 정지 | ○ | ISR 2 ≥ 2 |
| R2-2 | kafka2도 정지 | ○ | acks=all 실패, acks=1 성공이지만 HW가 안 올라 안 보임(Q1에서 직접 확인) |
| R2-3 | 성공 메시지가 사라지려면 | △ | "사라질 수 없지 않나" → 일반적인 장애로는 거의 맞음. 정답: 그 메시지를 가진 **2대의 데이터가 동시에 망가져야** 함(디스크 고장, 같은 랙/전원 동시 정전 — Kafka는 매 메시지 디스크 fsync 대신 복제를 믿음 → 그래서 운영은 브로커를 다른 랙/AZ에 분산), 또는 누가 unclean을 켜는 경우. 정밀화: unclean=false = "뒤처진 복제본이 리더가 되는 것을 막는 옵션", 잘라내기(truncation)는 그 결과 |
| R2-4 | min.insync 2인 이유 | ○ | 1대 장애·롤링 업데이트에도 쓰기가 멈추지 않으면서, 성공 메시지는 항상 2대 이상에 있음 |

- **Stage 5 문제 (채점 완료, 2026-12-15)**
  - Q1 채점(2026-12-15): (a) ✗ "늘어난다" 예측. 결과는 acks=1 3건(offset 5~7) 성공에도 P0 끝이 5에서 멈춤. 오해 포인트: kafka1·3은 P1·P2 리더이기도 하지만 **P0의 팔로워**이기도 함(Replicas 2,3,1) → P0 ISR이 {2}로 줄어듦. (b) ○ 재시작 후 8로 증가(복제 완료). (c) ○ "복제가 끝나야 HW가 올라간다" 정답. 보충: Kafka 4.x(ELR)는 ISR이 min.insync.replicas 미만이면 HW를 안 올림. 숨기는 이유 = 컨슈머가 본 메시지는 리더가 바뀌어도 살아남아야 함(안 그러면 읽은 메시지가 사라지고 같은 offset에 다른 메시지가 들어옴). "acks=1 성공 ≠ 안전하게 저장" → Q2로 연결
  - Q2 🔮 유실 만들기: `stage5-unclean` 토픽(replica-assignment 1:2:3, min.insync.replicas=1, unclean.leader.election.enable=true) → kafka3·kafka2 정지 → kafka1에 acks=all 전송 → kafka1 kill → kafka2만 시작 → 리더·메시지 → 전부 시작 후 메시지 → (d) unclean=false라면?
  - Q2 채점(2026-12-15): (a) ○ ISR {1} ≥ min.insync 1 → acks=all 성공. (b) 리더 2 ○ / "first, important 둘 다" ✗ → kafka2는 important 전에 꺼져서 없었음, unclean 선출 = ISR 밖의 뒤처진 복제본을 리더로. (c) ✗ "돌아올 것" → kafka1 브로커 로그로 확인: 시작 시 `initial high watermark 2`(important까지 확정으로 알고 있었음) → 새 리더 2를 따라가며 `Truncating to offset 1` = 자기 로그를 리더에 맞춰 **삭제**. 지금은 선호 리더로 리더 1 복귀했지만 이미 사라짐. 결론: acks=all "성공" + 유실 = min.insync=1과 unclean=true의 합작. (d) △ 리더 예측 ✗("kafka2가 최신이라 리더") → kafka2는 important가 없는 뒤처진 복제본이고 ISR 밖이라 리더 불가 → **Leader: none**, 보내기·읽기 모두 불가, kafka1이 돌아오면 important 그대로 보존(선생 사전 실험 c-min1 토픽에서 확인: Leader none / Isr 비어 있음 / Elr 1 → kafka1 복귀 후 ACKSALL 남아 있음). 결제엔 false 정답. 보충: false의 대가 = **가용성**(그동안 파티션 정지), true가 나은 곳 = 로그·클릭 수집처럼 몇 건 잃어도 멈추는 게 더 나쁜 데이터
  - Q3 💬 결제 토픽 설정(RF·min.insync·acks·unclean) 고르기 + 복제 3에 min.insync=3이면?
  - Q4 (보너스) 🔍 acks=0·1 Producer는 멱등성이 켜졌나? 로그의 `Instantiated an idempotent producer` 확인
  - Q3 채점(2026-12-15): (a) 복제 3 ○ / **min.insync 3 ✗** → 자기 (b) 답과 모순(1대만 꺼져도 쓰기 전부 실패, 롤링 재시작·업그레이드 때마다 장애). 정답 2: acks=all 성공 메시지는 항상 2대 이상에 있음 → 사라지려면 그 2대가 동시에 죽어야 함 / acks=all ○ / unclean=false ○. 보충: Producer 쪽도 실패 콜백 처리(실패를 무시하면 거기서 유실, Stage 2) + 멱등성. (b) ○ 1대 정지 → ISR 2 < 3 → NOT_ENOUGH_REPLICAS. 정밀화: ISR은 "켜져 있는"이 아니라 "리더를 따라잡고 있는" 복제본
  - Q4 채점: 관찰 ○ producer-3(acks=all)에만 찍힘. 이유 △ "오프셋 검사"가 아니라 **Producer ID + 파티션별 시퀀스 번호**로 브로커가 중복을 거름. acks=all에만 켜지는 이유: 리더 혼자 저장(acks=1)하면 리더 교체 때 시퀀스 기록이 사라질 수 있어 보장 불가 → `enable.idempotence`를 직접 안 정하면 acks가 all이 아닐 때 조용히 꺼짐, 직접 true + acks=1이면 시작 시 ConfigException
- **과제 2 재리뷰·과제 4 재실험 (2026-12-14, 커밋 6446436)**: 공용 설정 복사 ○, `Map<String, KafkaTemplate>` ○, `@Pattern` 검증 ○, `recordMetadata.partition()` ○, `@PreDestroy` ○. 🟡 `new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props))`는 `destroy()`가 팩토리를 안 닫음(spring-kafka 4.1.2 소스: overrides로 만든 경우에만 닫음) → `new KafkaTemplate<>(공용팩토리, Map.of(...))`로. ⚪ 컨트롤러 미사용 import, 미사용 `producerRecord`. 과제 4: acks=0 ○ 290ms offset -1(응답을 안 기다리므로), acks=1 ○ 128ms offset 4, acks=all ○ 소문자로 재전송 → 10543ms 후 `전송 실패`(예상대로 delivery.timeout 10초). 🟡 `ex.getMessage()`는 겉포장 `Failed to send`만 보여 줌 → 진짜 원인은 `getCause()`(`TimeoutException: Expiring 1 record(s)`), 예외 객체를 통째로 로그에 넘기기
- **추가 관찰 결과**: 학생 스크린샷(offset 2 보임)은 16:42 kafka1·kafka3 재시작 후(16:50 재정지 전) 화면이라 이미 복제가 끝난 상태였음 → Q1로 다시 관찰
- **과제 리뷰 (2026-12-14)**
  - 과제 1 ○ 클러스터 기동, yaml `bootstrap-servers` 3개
  - 과제 2 🔴 Producer 3개가 각자 `DefaultKafkaProducerFactory`를 새로 만들고 접속 주소를 **1개씩만**(acks=0→9092, 1→9093, all→9094) 넣음 → 그 브로커가 꺼진 뒤 처음 만들어진 Producer는 클러스터를 못 찾음(메타데이터 대기 `max.block.ms` 60초 후 실패). Stage 4처럼 공용 `ProducerFactory` + `Map.of(ACKS…)` 덮어쓰기로 바꾸면 yaml의 주소 3개를 물려받음 🔴 `producerRecord.partition()`은 **보낼 때 지정한** 파티션(지정 안 해서 null) → `recordMetadata.partition()` 🟡 팩토리가 Bean이 아니라 종료 시 Producer가 안 닫힘(Stage 4의 `@PreDestroy`) 🟡 같은 코드 3벌 → 클래스 1개 + `Map<String, KafkaTemplate>` 🟡 acks 검증 없음("2"·"ALL"도 all로 감) ⚪ 생성자 파라미터 `KafkaTemplate` 미사용, `sendA()`·미사용 import
  - 과제 3 ○ 리더 2 확인, acks=all 성공 예측 정답(ISR 2 ≥ 최소 2), offset 1·70ms. 리더는 3으로 넘어감. 재시작 직후 리더는 안 돌아오고 시간이 지나 2로 복귀 = **선호 리더 선출**(Replicas 목록 첫 번째가 선호 리더, `auto.leader.rebalance.enable=true`, 기본 300초마다 점검). 쏟아진 로그는 꺼진 브로커에 재접속을 시도하는 WARN(정상)
  - 과제 4 (kafka1·kafka3 정지, kafka2가 모든 파티션 리더): acks=0 실패 → 원인은 acks가 아니라 접속 주소(9092=kafka1). "0은 확인 안 하니 무조건 성공해야" 추론 **정답**(선생 실험에서 1대만 살아 있어도 성공, offset=-1). acks=1 성공 offset 2. acks=all 실패는 결과는 맞지만 **9094(kafka3)도 꺼져 있어** 같은 접속 문제일 수 있음 → 수정 후 `NOT_ENOUGH_REPLICAS` WARN 반복으로 실패하는지 재확인
  - 선생 확인: acks=1 메시지(offset 2)는 kafka2 로그 파일에는 있으나 **컨슈머가 읽을 수 있는 끝(High Watermark)은 2** → 지금 Kafka UI/컨슈머에 안 보임. 다음 관찰 과제로 출제
  - 과제 1: `docker-compose.cluster.yaml` — controller 1대(id 100) + 브로커 3대(id 1~3, 외부 포트 9092·9093·9094) + Kafka UI(8989). 기존 1대 구성은 `docker compose stop`으로 멈추기(`down`은 컨테이너와 데이터가 삭제됨). yaml `bootstrap-servers`에 3개 주소
  - 과제 2: `stage5` 패키지 — `stage5-messages` 토픽(파티션 3, 복제 3, `min.insync.replicas=2`), acks별(`0`/`1`/`all`) `KafkaTemplate` 3개, `POST /stage5/messages` (`{"key","value","acks"}`)
  - 과제 3: 🔮 리더 브로커 1대 정지 → 리더·ISR 변화, 전송 가능 여부 → 재시작 후 변화
  - 과제 4: 🔮 브로커 2대 정지 → acks별 결과·걸린 시간·offset 표 채우기
- **구성 메모**: 컨트롤러를 분리한 이유는 브로커 2대를 꺼도 리더/ISR 관리가 계속되게 하기 위함(겸임 3대면 2대 정지 시 컨트롤러 과반도 무너짐). 이 구성에서 컨트롤러는 1대뿐이라 단일 장애점 → 운영에서는 3대 이상. describe는 꺼질 일 없는 `controller` 컨테이너에서 실행
- **참고**: 복제 3 토픽 Bean 때문에 브로커 1대 환경(기존 compose, `KafkaTest`)에서는 `InvalidReplicationFactorException` 로그가 남지만 앱과 테스트는 동작함. `KafkaTest`의 5초 제한은 PC가 느리면 실패할 수 있음 → 10초 권장

---

## Stage 4. 메시지 포맷 & 테스트 — ✅ 완료 (2026-12-10)

**복습 과제 채점 (2026-12-10)**

| # | 과제 | 결과 | 피드백 |
|---|---|---|---|
| R1 | 멈춘 컨슈머 복구 | ○ | P0 책갈피 3 / LAG 0 확인. "1000개가 오면 말이 안 된다" 정답. 보충: 데이터를 수정하는 게 아니라 **건너뛰는 것**(메시지는 수정 불가) → 그 메시지는 처리 안 된 채 유실, 앱도 내려야 하고, 복구 전까지 다른 파티션도 멈춤 → Stage 6 |
| R2-1 | 테스트 메서드 추가 | ○ | 실패 정답(같은 컨텍스트의 Store를 공유해서 쌓임). 수정 방법은 해설: eventId를 UUID로 + "이 eventId가 들어 있는가"로 검증 |
| R2-2 | Stage 2 테스트 간섭 | ○/△ | 결론 정답. 이유 보완: send 때문이 아니라 `@SpringBootTest`가 **리스너까지 띄워서** 9092의 같은 그룹에 들어가기 때문. 그래서 Producer를 Mock으로 바꿔 아무것도 안 보내는 `MessageControllerTest`도 간섭함 |

- **Stage 4 문제 1차 채점 (2026-12-10)** — 선생이 복사본 프로젝트 + 임베디드 브로커로 재현해서 확인

| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| Q1(a) | 다른 패키지 타입으로 받기 | ○ | 예측·이유 모두 정답(헤더의 타입과 받는 타입이 다름) |
| Q1(b) | 실험 | △ | 실패한 것은 맞지만 붙인 로그의 `sun.misc.Unsafe` WARNING은 원인이 아님(JDK 25 경고, 무해). 진짜 에러: `ConsumerRecord`로 받으면 `ClassCastException`(메서드 진입 후 `record.value()`에서), 이벤트로 바로 받으면 `Cannot convert from [dto...] to [delivery...]`. 둘 다 **재시도 없이 1번 만에 건너뛰고 커밋**(재시도해도 소용없는 예외로 분류) |
| Q1(c) | 클래스가 아예 없음 | ○ | `Class not found`. 단 (b)와 달리 건너뛰지 못하고 **무한 반복** |
| Q1(d) | 해결책 | ○ | 2개 제시: ① 문자열 + ObjectMapper ② 헤더 없이 `spring.json.value.default.type`. 보충: 헤더가 있으면 헤더가 우선 → `use.type.headers=false`도 함께(재현으로 동작 확인). yaml 전역이면 앱 전체가 한 타입이 되므로 리스너 `properties`에. ③ `spring.json.type.mapping` |
| Q2(a) | 모르는 필드 추가 | ✗(예측) | 컨슈머도 **정상 처리**, 모르는 필드는 무시 |
| Q2(b) | price 누락 | ○ | 정상 처리되고 `price=null`. API의 `@Valid`를 거치지 않으므로 컨슈머도 null 대비 필요 |
| Q2(c) | 타입 불일치 | ○ | 역직렬화 실패. "offset이 안 바뀌나 보다" 추측 **정답**: P0 CURRENT 2 / END 3 / LAG 1. 재현에서 약 25초 동안 4만 번 이상 반복, 같은 컨슈머가 맡은 **다른 파티션도 멈춤** |
| Q2 공통 | 발송은 왜 성공? | 해설 | 브로커는 value를 byte[]로만 봄 → 내용 검증 없음. "발송 성공 ≠ 처리 가능" |
| Q3(a) | earliest인 이유 | △ | "항상 offset을 초기화"가 아니라 **책갈피가 없을 때만** 적용. `latest`면 파티션 할당 전에 발행된 메시지를 지나쳐서 실패 — 메시지 1건이어도 발생(개수 문제 아님). Stage 1 Q2부터 반복되는 약점 |
| Q3(b) | 테스트 추가 시 | 미답변 | → R2 |
| Q4 | KafkaTest 간섭 | ○/미답변 | 전반부 정답(별도 브로커·포트). Stage 2 테스트 부분 미답변 → R2 |

- **Stage 6에서 이어질 내용**: 리스너 안의 예외는 건너뛰기(조용한 유실), **역직렬화 예외는 무한 루프** → `ErrorHandlingDeserializer` + DLT
- **정정 ① (선생)**: `LocalDateTime` → `Instant` 변경은 **호환성을 깨는 스키마 변경**이었음. 토픽 P2 offset 0·1은 `Z` 없는 시각이라, 새 그룹이 earliest로 읽으면 P2에서도 무한 루프(재현 확인). 기존 그룹은 이미 지나가서 영향 없음
- **정정 ② (선생)**: "MySQL이 없으면 앱이 안 뜬다"고 안내했으나, 재현 때 DB 로그인이 실패(`Access denied`)했는데도 컨텍스트는 정상 기동함
- **과제 5·6 채점 (2026-12-08)**: 과제 5 ○ (Kafka UI에서 JSON value + `__TypeId__: com.kafkastudy.stage4.dto.OrderCreatedEvent` 확인). 과제 6 ○ — `ReceivedOrderStore` 분리(방어적 복사 `List.copyOf` 굿), `@EmbeddedKafka(partitions=3)` + `${spring.embedded.kafka.brokers}`, Awaitility. 선생 실행 결과 통과, `bootstrap.servers = [localhost:63732]`(랜덤 포트 = 임베디드 확인). 학생 로그의 `QuorumController id=0`도 임베디드 증거(Docker 브로커는 id 1). 리뷰: 🟡 `count()==1`·`get(0)`·고정 eventId → 테스트 추가 시 깨지기 쉬움(eventId로 포함 여부 검증 + `@BeforeEach clear()` + UUID) 🟡 `send()` future 무시 → 발행 실패 시 5초 기다린 뒤 엉뚱한 실패 메시지, `get(타임아웃)` 먼저 ⚪ 미사용 import
- **피드백 반영 확인 (2026-12-08, 커밋 5aa7e51)**: 입력 검증(`spring-boot-starter-validation` + `@Valid` + `@NotBlank`/`@Positive` 등) ○, `Instant` ○, `@PreDestroy`로 `kafkaTemplate.destroy()` ○. 수신 목록은 별도 Store 대신 **컨슈머 안의 private 리스트**로 구현 → 테스트에서 꺼낼 방법(getter)이 없음, 매 메시지마다 리스트 전체를 로그로 찍음(계속 커짐). `KafkaTest`의 9092 고정 포트는 그대로 → 과제 6에서 정리
- **Part A 리뷰 (2026-12-08)** — 결과물: `stage4/dto/OrderCreatedEvent`·`OrderRequest`, `stage4/producer/Stage4Producer`, `stage4/consumer/Stage4Consumer`, `stage4/controller/Stage4MessageController`(`POST /orders`), `stage4/topic/Stage4Topic`, `test/stage4/kafka/KafkaTest`(빈 껍데기)
  - 잘한 점: `@KafkaListener(properties)`로 이 리스너만 JacksonJsonDeserializer ○, JSON 템플릿을 Bean 아닌 필드로 ○, key=orderId ○, `OrderCreatedEvent.of(request)`로 eventId·시각 서버 생성 ○, Stage 3 그룹 B `Acknowledgment` 제거 ○. 브로커 확인: `__TypeId__:com.kafkastudy.stage4.dto.OrderCreatedEvent` 헤더 + JSON value, 그룹 LAG 0
  - 🔴 입력 검증 없음: 브로커의 offset 0 메시지가 **orderId·상품·수량·가격 전부 null, key=null** → 깨진 이벤트가 그대로 발행됨. key가 null이면 Sticky Partitioner → 주문별 순서 보장 깨짐. 최소 orderId 필수 검증(400 응답)
  - 🔴 `ReceivedOrderStore` 미구현 → Part B 테스트에 필요
  - 🟡 `LocalDateTime` → `Instant` 권장: 시간대 정보가 없어 서버/서비스 간 해석이 달라질 수 있음 (JSON에도 `2026-12-08T14:48:19` 처럼 오프셋 없이 나감)
  - 🟡 `new KafkaTemplate(factory, overrides)`는 내부에 **별도 ProducerFactory 복사본(=별도 KafkaProducer)**을 만들지만 Bean이 아니라 종료 시 `destroy()`가 호출 안 됨 → 버퍼에 남은 메시지가 종료 시 유실될 수 있음. `@PreDestroy`에서 `kafkaTemplate.destroy()`
  - 🟡 `KafkaTest`의 `brokerProperties`에 `localhost:9092` 고정 → Docker Kafka와 포트 충돌, 격리 목적에 어긋남. 고정 포트 대신 `spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}`
  - ⚪ 이벤트(서비스 간 계약)와 API 요청 DTO를 같은 `dto` 패키지에 둠 → `event` 패키지 분리 권장(문제에서 다룰 타입 헤더 이슈와 연결). `Stage4Topic`은 `@Component`보다 `@Configuration`이 관례. 컨슈머 로그 라벨 `[MessageConsumer...]`/"결제 성공" 복붙 흔적
  - 환경 확인: 메인 클래스패스는 **Jackson 3만** 있음 → `JacksonJsonSerializer`/`JacksonJsonDeserializer` 사용 (구 `JsonSerializer`는 Jackson 2용). 테스트엔 `@EmbeddedKafka`(spring-kafka-test), Awaitility 4.3 있음. Testcontainers는 없음
  - 과제 1: `stage4.event.OrderCreatedEvent` record (eventId, orderId, productName, quantity, price, occurredAt)
  - 과제 2: `Stage4KafkaConfig` — `stage4-orders` 토픽(파티션 3)
  - 과제 3: `OrderEventProducer` — 전역 설정은 그대로 두고 Stage 4만 JSON. `new KafkaTemplate<>(producerFactory, Map.of(VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class))`를 **Bean이 아닌 필드로** (Bean으로 만들면 Boot 기본 KafkaTemplate이 사라져 Stage 2 깨짐). key=orderId, future 반환. `POST /orders`
  - 과제 4: `OrderEventConsumer` — `@KafkaListener(properties = {...})`로 이 리스너만 `JacksonJsonDeserializer` + trusted packages. `ReceivedOrderStore`(스레드 안전 리스트)에 저장
  - 과제 5: Kafka UI에서 value(JSON)와 headers(`__TypeId__`) 확인
  - 과제 6: `@EmbeddedKafka` + `@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")` + Awaitility로 발행→수신 검증. Docker Kafka 끈 상태로도 통과해야 함 (MySQL은 필요)

---

## Stage 3. Consumer 기초 — ✅ 완료 (2026-12-07)

**결과물**: `stage3/consumer/MessageConsumer`(그룹 A·B 리스너, `ConsumerRecord`로 로그), `stage3/config/Stage3KafkaConsumerConfig`(`stage3KafkaListenerContainerFactory`, AckMode.MANUAL), yaml consumer 설정(`auto-offset-reset: earliest`)

**과제 채점 (2026-12-07)**
| # | 과제 | 결과 | 피드백 |
|---|---|---|---|
| 2 | 다른 그룹 비교 | ○(해석 정정) | 동작 정상. 해석 오개념 "나눠 가진다" → 실제는 **두 그룹이 각각 전부** 수신 |
| 3 | 앱 2개 리밸런싱 | ○ | 그룹마다 3:2로 분할 확인. 그룹마다 3개 쪽이 다른 이유: **RangeAssignor**(로그 `protocol='range'`)가 멤버 ID(랜덤 UUID) 정렬 순으로 앞 멤버에게 나머지 파티션을 줌 → 그룹별로 정렬 결과가 달라짐. keyA(p4)는 8080-A·8081-B, keyB(p0)는 8080-B·8081-A → 그룹마다 정확히 한 번. 종료 시 8080이 5개 전부 회수(generation 5) |
| 3+ | 로그 속 `Found no committed offset` + `Resetting offset ... to 5` | 선생 해설 | earliest인데 0이 아닌 5로 리셋된 이유: 11월 말 메시지가 **retention(7일)으로 삭제** → earliest=latest(p2:5, p3:2). committed offset도 **그룹이 7일 넘게 비어 있어서 만료**(`offsets.retention.minutes`). 오늘 메시지가 온 p0·p4만 새로 커밋됨 |
| 4 | 수동 커밋 | ○(수정 필요) | 팩토리 Bean 이름 충돌 회피 ○, `Acknowledgment` 사용 ○. 🔴 **그룹 B까지 MANUAL 팩토리 사용** → 과제는 A만. B는 기본(BATCH)으로 둬야 Q1에서 비교 가능 (`containerFactory`·`Acknowledgment` 파라미터 둘 다 제거). 🟡 직접 `new`한 팩토리는 Boot의 `spring.kafka.listener.*` 설정을 안 받음 → `ConcurrentKafkaListenerContainerFactoryConfigurer`. ⚪ Boot에선 `@EnableKafka` 불필요 |
| 4+ | "받았다고 직접 표시하는 방식?" | ○ | 정확히는 "여기까지 처리 끝, 책갈피 옮겨도 됨" 표시. offset 4를 ack → **5**가 커밋됨(committed offset = 다음에 읽을 위치. `kafka-consumer-groups --describe`에서 p0 CURRENT-OFFSET 13 = 마지막 처리 12 + 1). MANUAL은 poll 묶음 처리 후 커밋, MANUAL_IMMEDIATE는 즉시 |

**문제 1차 채점 (2026-12-07)**
| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| 필수 수정 | 그룹 B 기본 팩토리 복귀 | △ | `containerFactory`는 뺐지만 **`Acknowledgment` 파라미터를 남김** → BATCH 모드라 주입 불가 → 리스너 호출 전에 예외 → 기본 에러 핸들러가 재시도("Record in retry and not yet recovered") 후 포기·커밋 → 그룹 B가 "안 받은" 것처럼 보임. R1로 직접 원인 찾기 |
| Q1(a) | ack 안 하면 실행 중 재수신? | ✗ | 예측 "앞의 3개를 또 받음"은 MQ식 사고. Kafka는 **브로커가 안 보낸 걸 다시 밀어주지 않음**. 컨슈머는 메모리 속 **position**에서 이어서 poll → 4번째만 받음. 커밋은 재시작/리밸런스 때 **어디서 다시 시작할지**에만 영향. 실험은 그룹 B 에러에 섞여 불명확 → R2 |
| Q1(b) | 재시작하면? | ○/△ | 그룹 A 4개 전부 재수신 정답. 그룹 B는 "4개 다 처리"보다는 **재시작 시 아무것도 다시 안 받음**이 핵심 |
| Q2(a)(b) | 커밋 전/후 장애 | ○ | (a) 유실 (b) 중복 정답 |
| Q2(c) | 용어 | △ | (a) **at-most-once**(최대 한 번, 유실 가능) (b) **at-least-once**(최소 한 번, 중복 가능). 실무 기본은 at-least-once + 멱등 처리(Stage 6) |
| Q2(d) | BATCH 100건 중 50번째 장애 | ✗ | "처리됨 ≠ 커밋됨". BATCH는 묶음 **전부** 처리 후 한 번 커밋 → 50번째에서 죽으면 이 묶음은 커밋 0 → **1번째부터** 다시 → 49건 중복. RECORD 모드면 50번째부터 |
| Q3(a) | concurrency 3 | ○ | 2·2·1 정답(Range: 5÷3=1 나머지 2 → 앞 2명이 1개씩 더). 스레드 이름 미답변: `...Container#N-0-C-1`, `#N-1-C-1`, `#N-2-C-1` (가운데 = concurrency 순번) |
| Q3(b) | concurrency 6 | ○ | 1개 놂(빈 할당). 파티션 수 = 그룹 병렬 처리 상한 |
| Q4 | 앱 실행 중 @SpringBootTest | △ | 리밸런스로 파티션 나눠 갖는 것 정답. **결과 누락**: 테스트 컨텍스트의 리스너가 그룹 A·B 멤버로 들어와 일부 파티션을 가져가고, 그 사이 메시지를 **테스트가 처리·커밋** → 실행 중인 앱은 그 메시지를 영영 못 받음(앱 입장에선 유실). 테스트 종료 시 또 리밸런스. 해결은 Stage 4(전용 브로커, 테스트에서 `spring.kafka.listener.auto-startup=false`, 별도 group id) |

**복습 과제 (2026-12-07)**: 앱 재시작으로 로그가 사라져, 학생 요청으로 **선생이 해설**함 (자력 풀이 아님)
- R1 해설: 그룹 B는 BATCH 모드인데 `Acknowledgment` 파라미터를 요구 → 리스너 메서드 **호출 전** 인자 해석 단계에서 예외(`No Acknowledgment available ... must have a MANUAL AckMode`) → `DefaultErrorHandler`가 해당 offset으로 **seek(되감기)**해서 재시도, 기본 `FixedBackOff(0, 9)` = 총 10번 → 소진 후 "recovered" = **에러 로그만 남기고 건너뜀 + 커밋** → LAG 0인데 처리 로그 없음 = **조용한 유실**. 메시지 내용 자체가 문제(poison pill)라면 재시도는 무의미 → Stage 6(DLT)로 연결
- R2 해설(예상 결과): ack 주석 → 3개 받음, CURRENT-OFFSET 그대로·LAG 3 → 실행 중 4번째: **4번째만** 받음(position은 메모리에서 전진), LAG 4 → 재시작: 책갈피부터 **4개 전부** 재수신, 그룹 B는 재수신 없음 → 그룹 B 스레드 `#N-0-C-1`, `#N-1-C-1`, `#N-2-C-1`
- **Stage 6에서 다시 확인할 약점**: 처리됨 ≠ 커밋됨(Q2(d)), position vs committed offset(Q1(a)), 기본 에러 핸들러의 재시도 후 스킵

---

## Stage 2. Producer 기초 — ✅ 완료 (2026-11-26)

**결과물**: `stage2/config/KafkaConfig`(NewTopic), `stage2/producer/MessageProducer`(whenComplete 콜백 로그), `stage2/controller/MessageController`(`POST /messages` → 202), `stage2/dto/SendRequest(key, value)`, 테스트 2개. 과제 4: 브로커에 `stage2-messages` 13건(p0:8, p1:2, p2:3) 확인.

**코드 리뷰 (2026-11-26)**
- 잘한 점: `whenComplete`로 성공/실패 분기, 실패 시 예외 객체까지 로깅, `ProducerRecord`에서 key를 꺼낸 점, DTO를 record로, 202 사용
- 🔴 필수: 빈 이름 충돌 위험 — `KafkaConfig` 클래스명/`topic()` 메서드명이 너무 일반적. Stage 3+에서 같은 이름 쓰면 `ConflictingBeanDefinitionException`/빈 오버라이딩 금지로 기동 실패 → `Stage2KafkaConfig`, `stage2MessagesTopic()` 등으로
- 🟡 권장: 토픽명 문자열이 KafkaConfig·Controller·Test 3곳에 중복 → 상수 하나로
- 🟡 권장: `MessageControllerTest`는 앱을 따로 띄워야 동작하는 수동 테스트 → Stage 4에서 제대로
- ⚪ 사소: 테스트 미사용 import, DB 비밀번호 환경변수화(`${DB_PASSWORD:1234}`) 미적용

**문제 1차 채점 (2026-11-26)**
| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| Q1(a) | 콜백 스레드 | ○ | HTTP 스레드와 다름 정답. 정확한 이름: `kafka-producer-network-thread \| producer-1` = Sender I/O 스레드(프로듀서당 1개). 보충: future가 이미 완료된 뒤 `whenComplete`를 걸면 호출한 스레드에서 실행됨 |
| Q1(b) | 콜백에서 2초 작업 | △ | "메인 스레드 점유"는 오답 → 막히는 건 **I/O 스레드 1개**. 다른 배치 전송·ack 처리 전부 정지 → 버퍼(`buffer.memory` 32MB) 가득 → `send()`가 `max.block.ms`까지 블로킹 → HTTP 스레드도 막힘. "서버 전체가 나빠진다"는 결론은 경로는 다르지만 맞음. 콜백은 가볍게, 무거운 일은 별도 Executor |
| Q2(a) | 테스트가 검증하는 것 | ✗ | assert가 없어 **아무것도 검증 안 함**. 확인되는 건 "send() 호출이 동기 예외를 안 던진다"뿐. 결과는 테스트 끝난 뒤 콜백 로그로만 |
| Q2(b) | 브로커 끄면? | ○(정정) | 1차 채점에서 선생이 "통과"라고 했으나 **틀렸음** → R1 실험 결과 **실패**가 맞음(예측 정답). 이유: 메타데이터 60초 대기 후 `KafkaTemplate`이 **즉시 실패(immediate failure)**를 감지해 호출 스레드(main)에 `KafkaException: Send failed` 동기 throw. 실패 경로 2개: ① send() 시점 즉시 실패(메타데이터 없음, 직렬화 오류) → 동기 예외 ② 전송 후 실패(메타데이터는 있는데 브로커가 나중에 죽음) → future/콜백으로만, `delivery.timeout.ms`(120초) 후. ②번이면 옛 테스트는 초록 |
| Q2(c) | 검증하게 만들려면 | ○ | 방향 정답: future 반환 → 테스트에서 `get()`/`join()` 후 partition/offset assert. 실패 시 `ExecutionException` → R2로 구현 |
| Q3(a) | "success"는 사실? | ○ | 정답. 더 근본적으로 컨트롤러는 결과가 오기 **전에** 응답함 → 의미상 "accepted(접수)"가 맞음 |
| Q3(b) | 실패를 알려야 한다면 | △ | 설계(결과 반환/예외 전파 후 에러 코드)는 맞음. **대가 누락**: HTTP 스레드가 브로커 ack까지 대기 → 응답 지연↑, 처리량↓, 브로커 느리면 스레드 풀 고갈. 대안: 컨트롤러가 `CompletableFuture`를 그대로 반환(Spring MVC 비동기 요청) |
| Q4 | 파티션 3→5 | ○(실험) | 예측은 빗나갔지만 실험으로 원인까지 찾음. `hash(key) % 3` → `% 5`로 매핑 변경. 기존 메시지는 **이동 안 함** → user1 메시지가 두 파티션에 나뉘어 순서 깨짐. 파티션은 늘리기만 가능. Stage 1 Q3(d) "`__consumer_offsets`가 처음부터 50개인 이유"와 같은 원리 |

**복습 과제 채점 (2026-11-26)**
| # | 과제 | 결과 | 피드백 |
|---|---|---|---|
| R1 | 브로커 끄고 테스트 | ○ | 실험 완료. 반복 로그는 메시지 재전송이 아니라 **메타데이터를 얻으려는 재접속**(`reconnect.backoff.ms` 50ms → 최대 1초, Kafka 4.x rebootstrap). 레코드는 파티션을 못 정해서 버퍼에도 못 들어감. ERROR 로그 스레드가 `[main]` = 동기 예외. `max.block.ms=3000`은 미적용(60000ms) |
| R2 | future 반환 + assert | ○+ | `send()`가 future 반환, 테스트에서 `thenAccept(assert).join()` → assert 실패 시 `CompletionException`으로 테스트 실패, 정상 동작. 보완: 타임아웃 없음(`get(10, SECONDS)` / `orTimeout`). **요구 이상 구현**: 컨트롤러가 `CompletableFuture<ResponseEntity>` 반환(Spring MVC 비동기) + `exceptionally`로 500, `@MockitoBean`·RANDOM_PORT 테스트 |
| 필수 | 빈 이름 | ○ | `Stage2KafkaConfig` / `stage2MessagesTopic()` 완료 |

**R2 코드 리뷰 (선생이 `./gradlew test --tests 'com.kafkastudy.stage2.*'` 실행: 4개 중 1개 실패)**
- 🔴 `MessageControllerTest.sendTest()` 실패 — 컨트롤러가 이제 바디 없이 202를 주는데 여전히 `"success"` 바디를 기대. 옛 테스트라 삭제 대상
- 🟡 `sendSuccessTest`는 stub 없이 통과 → Mockito 기본값이 완료된 future를 돌려줘서 우연히 성공. `given(...).willReturn(completedFuture(...))`로 의도를 명시
- 🟡 컨트롤러의 `exceptionally`는 ②(비동기 실패)만 잡음. ①(동기 `KafkaException`)은 메서드 밖으로 던져져 Spring 기본 에러 처리로 500 → 결과는 같지만 경로가 다름. 테스트도 ②만 검증
- ⚪ 이제 브로커 ack 후 응답하므로 "Kafka 저장 완료"까지 보장. 202 유지해도 무방(컨슈머 처리는 아직)

---

## Stage 1. 핵심 개념 — ✅ 완료 (2026-11-23)

**실습**: 실습 1~4 및 Q1·Q2 실험은 다른 PC에서 수행 완료(사용자 보고).

**문제 1차 채점 (2026-11-23)**
| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| Q1 | key 없이 보내면 골고루 퍼질까? | ○ | 결론(안 퍼짐) 정답. 이유 보완: key가 null이라 해시 불가 → **Sticky Partitioner**가 배치가 찰 때(batch.size 16KB)까지 한 파티션에 몰아 보냄(배치 효율). 데이터가 많아지면 장기적으로는 분산됨. 옛날(2.4 이전)엔 라운드로빈 |
| Q2 | `--from-beginning` 유무 | △ | offset 관련이라는 방향은 맞음. 오개념 2개: ① console-consumer는 `--group` 없으면 **매번 새 랜덤 그룹** → 책갈피가 없음 → `auto.offset.reset=latest`(지금부터 오는 것만) → 사과/바나나/포도 안 뜸 ② `--from-beginning` = `earliest` = 로그에 남은 **맨 처음 offset부터 전부**("안 읽힌 것부터"가 아님). 또 책갈피가 이미 있는 그룹이면 `--from-beginning`은 무시됨 |
| Q3 | `__consumer_offsets` | △ | (a)○ 그룹별·토픽별·파티션별 committed offset. (b)△ 토픽마다가 아니라 클러스터에 하나, **처음으로 컨슈머 그룹이 코디네이터를 찾을 때** 자동 생성. (c)✗ **compact** — key(그룹+토픽+파티션)별 최신 offset만 의미 있음. (그룹 offset 만료 `offsets.retention.minutes`=7일은 tombstone으로 처리). (d)✗ `offsets.topic.num.partitions` 기본 50 → hash(group.id)%50 파티션의 리더 브로커가 그 그룹의 **코디네이터** → 부하 분산. 나중에 바꾸면 매핑이 깨지니 처음부터 넉넉히 |
| Q4 | retention 지났는데 남은 메시지 | ✗ | 삭제는 메시지 단위가 아니라 **세그먼트 단위**. 세그먼트 안의 가장 최신 메시지가 retention을 넘어야 그 세그먼트 통째로 삭제. ⚠️ 정정(2026-12-07): 처음에 "active segment는 절대 삭제 안 됨"이라고 설명했으나 **틀림** — active segment도 모든 메시지가 retention을 넘으면 브로커가 빈 세그먼트를 새로 열고(roll) 삭제함. Stage 3에서 11월 말 메시지가 전부 사라진 것(p2 earliest=latest=5)이 증거. 오개념: "offset에서 사라진다" → offset 번호는 절대 재배치 안 됨, log start offset만 앞으로 이동 |

**복습 문제 채점**
| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| R1 | `--group study` 재실행 시 `--from-beginning` | ○ | 정답. 그룹에 committed offset이 있으면 `auto.offset.reset`(=from-beginning)은 무시 → 딸기·수박만. Q2 오개념 해소 |
| R2 | 세그먼트 7일 롤 + retention 7일 최악의 경우 | ○ | 정답 약 14일(+ retention 체크 주기 5분). ~~보충: 트래픽이 끊기면 더 길어질 수 있음~~ → 정정(2026-12-07): 틀림. 트래픽이 끊겨도 active segment의 최신 메시지가 retention을 넘으면 roll 후 삭제되므로 더 길어지지 않음 |

**복습 포인트**: auto.offset.reset(latest/earliest)과 committed offset의 우선순위, 세그먼트 단위 삭제, compaction 용도 → Stage 3(Consumer)에서 다시 나옴

---

## Stage 0. 환경 구축 & 첫 만남 — ✅ 완료 (2026-11-18)

**결과물**
- `docker-compose.yaml`: KRaft 브로커 1대(`apache/kafka:4.1.0`, combined mode) + Kafka UI(8989)
- 리스너: `INTERNAL://kafka:29092`(컨테이너 간), `EXTERNAL://localhost:9092`(호스트), `CONTROLLER://:9093`

**실습**: `stage0-hello` 토픽 생성 → console-producer/consumer로 송수신 → Kafka UI에서 offset 0~2 확인. 통과.

**개념 질문 채점**
| # | 질문 | 결과 | 피드백 |
|---|---|---|---|
| 1 | 메시지 큐 vs 분산 커밋 로그 | △ | 읽어도 안 지워짐/replay는 맞음. "전부 영구 보관"은 오답 → Retention으로 삭제됨. 핵심 누락: offset을 컨슈머 쪽이 관리해서 여러 그룹이 독립적으로 읽음 (MQ는 ack 시 삭제, 한 컨슈머만 수신) |
| 2 | KRaft / `broker,controller` 의미 | △ | ZooKeeper 대체는 맞음. 컨트롤러 = 클러스터 메타데이터(브로커 생존, 토픽/파티션, 리더) 관리. `broker,controller` = 한 노드가 두 역할(combined mode)이라는 후반부 답변 누락 |
| 3 | kafka-ui가 `kafka:29092`를 쓰는 이유 | ○ | 리스너 구분 정확. 예측 보정: "반영 안 됨"이 아니라 "연결 자체 실패"(컨테이너 안 localhost = 자기 자신). advertised 주소로 재접속한다는 점은 Stage 5에서 다시 다룸 |

- 3번 "예측 후 실험"(kafka-ui bootstrap을 `localhost:9092`로 바꿔보기)은 건너뜀 → 나중에 해볼 수 있음

**복습 포인트**: Retention, 컨슈머가 offset을 관리한다는 점 (Stage 1·3에서 다시 나옴)

---

## 환경 메모

- 이 PC(Windows, 사용자 폴더 한글): JDK는 IntelliJ가 받은 `~/.jdks/openjdk-25.0.2`
- `gradlew test` 시 `byte-buddy-agent ... Error opening zip file` 경고 → Gradle 캐시 경로의 한글 때문.
  빌드는 성공하지만 Stage 4(Mockito)에서 문제될 수 있음. 해결: 사용자 환경변수 `GRADLE_USER_HOME=C:\gradle-home`

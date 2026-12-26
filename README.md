# Universal Team

팀, 팀 채팅, TAB 팀 심볼을 관리하는 Fabric 모드 (Minecraft 1.21.1)

[Universal Nickname](https://github.com/playverse-studio/universal-nickname)과 Fabric Language Kotlin이 필요합니다.

## 명령어

`/teams` 대신 `/팀`도 쓸 수 있습니다.

| 명령어 | 설명 |
|---|---|
| `/teams list`, `/teams info <팀>` | 팀 목록, 팀 정보 |
| `/teams join <팀>`, `/teams leave` | 가입, 탈퇴 |
| `/teams promote <플레이어>` | 팀장 넘기기 |
| `/tc`, `/gc` | 팀 채팅, 전체 채팅으로 전환 |

관리자(권한 레벨 2) 전용

| 명령어 | 설명 |
|---|---|
| `/teams create <ID> <색상> <이름>`, `/teams delete <팀>` | 팀 생성, 삭제 |
| `/teams add <팀> <플레이어>`, `/teams remove <플레이어>` | 팀원 배정, 제외 |
| `/teams leader <팀> <플레이어>` | 팀장 지정 |
| `/teams color <팀> <색상>`, `/teams symbol <팀> [심볼]` | 색상, 심볼 변경 |
| `/teams tab on\|off` | TAB 심볼 표시 |

## API

`io.github.playverse.team.api.Teams`에서 시작하면 됩니다. 저장과 클라이언트 동기화는 자동으로 처리됩니다.

```kotlin
val red = Teams.create("red", "빨강팀", ChatFormatting.RED) ?: Teams.get("red")!!
Teams.join(red, player)
Teams.setLeader(red, player.uuid)

Teams.of(player)?.broadcast(server, Component.literal("화이팅!"))
```

서버 스레드에서만 호출하세요. 팀을 바꾸는 메서드는 서버가 실행 중일 때만 쓸 수 있습니다.

### 의존성 추가

`settings.gradle.kts`

```kotlin
includeBuild("mods/universal-nickname")
includeBuild("mods/universal-team")
```

`build.gradle.kts`

```kotlin
implementation("io.github.playverse:universal-team") {
	targetConfiguration = "namedElements"
	isTransitive = false
}
```

`fabric.mod.json`

```json
"depends": { "universal_team": "*" }
```

## 빌드

단독으로 빌드하려면 `universal-nickname`을 옆 폴더에 받아 두세요.

```
./gradlew build
```

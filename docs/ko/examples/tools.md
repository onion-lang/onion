<!-- en: f9e52d688d -->
# tool

`tool`은 권한의 경계를 검사받는 함수입니다. 선언 하나로 CLI, `--help`, 기계가 읽을 수 있는 계약, `--plan` 예행 실행이 생깁니다. 그리고 컴파일러는 본문이 선언을 넘어설 수 없음을 증명합니다(넘어서면 해당 호출 위치에 `E0077`, 지나치게 많이 선언하면 `E0078`).

에이전트가 차례로 쓰는 세 명령입니다.

```bash
$ onion Snapshot.on --contract
[{"tool":"snapshot","params":[{"name":"src","type":"String","role":"positional"},
  {"name":"dst","type":"String","role":"positional"},
  {"name":"tag","type":"String","role":"flag","default":"latest"}],
  "returns":"Int","capabilities":["read(src)","write(dst)","console"]}]

$ onion Snapshot.on notes.txt backup.txt --plan
plan: `snapshot` would
  read    src = notes.txt
  write   dst = backup.txt
  console
(nothing was executed)

$ onion Snapshot.on notes.txt backup.txt --tag nightly
snapshot [nightly]: 1 file copied
```

**Snapshot.on**

```onion
tool snapshot(src: String, dst: String, tag: String = "latest"): Int
  requires { read(src), write(dst), console }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  IO::println("snapshot [" + tag + "]: 1 file copied")
  return 0
}
```

필수 매개변수는 위치 인수가 되고, 기본값이 있는 매개변수는 `--name` 플래그가 되며, 기본값이 `Boolean`이면 스위치가 됩니다. 플래그를 주지 않으면 기본값이 언어 안에서 원래의 식 그대로 계산됩니다.

전체 시연은 저장소의 `run/ToolDemo.on`입니다. 지저분한 입력을 위한 `shape` 경계와 효과를 위한 권한 경계를 결합한 로그 요약 도구입니다. 가이드의 해당 장에서 모든 부분을 설명합니다: [tool과 권한](../guide/tools.md).

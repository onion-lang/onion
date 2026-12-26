<!-- en: f9e52d688d -->
# Tool

`tool` là một hàm có ranh giới khả năng được kiểm tra. Một khai báo cho bạn CLI, `--help`, một hợp đồng máy đọc được và lần chạy thử bằng `--plan`. Trình biên dịch chứng minh rằng phần thân không thể vượt quá khai báo (`E0077` tại lời gọi vi phạm nếu nó thử; `E0078` nếu khai báo thừa).

Trình tự ba lệnh mà một tác tử làm theo:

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

Tham số bắt buộc trở thành đối số theo vị trí; tham số có giá trị mặc định trở thành cờ `--name`; mặc định kiểu `Boolean` trở thành công tắc. Giá trị mặc định của cờ vắng mặt được tính như biểu thức gốc, ngay trong ngôn ngữ.

Bản minh họa đầy đủ là `run/ToolDemo.on` trong kho: một tool tóm tắt log, kết hợp ranh giới `shape` cho dữ liệu vào lộn xộn với ranh giới khả năng cho các hiệu ứng. Chương hướng dẫn giải thích từng phần: [Tool và khả năng](../guide/tools.md).

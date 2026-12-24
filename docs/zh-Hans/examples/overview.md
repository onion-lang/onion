<!-- en: 69d107ead3 -->
# 示例概览

本章提供实用的 Onion 程序示例，展示各种语言特性和编程模式。

<!-- en: 2a2ceffcb7 -->
## 示例程序

所有示例都在 Onion 仓库的 `run/` 目录中。

<!-- en: 19d2911712 -->
### 基础程序

- [Hello World](basic.md#hello-world) - 简单的输出
- [数组](basic.md#arrays) - 操作数组
- [用户输入](basic.md#user-input) - 读取输入

<!-- en: 08d4ee40f5 -->
### 面向对象示例

- [类与对象](oop.md#classes-and-objects) - 面向对象基础
- [继承](oop.md#inheritance) - 扩展类
- [接口](oop.md#interfaces) - 实现接口

<!-- en: 84f18d4ab0 -->
### 函数式编程

- [Lambda 表达式](functional.md#lambda-expressions) - 匿名函数
- [闭包](functional.md#closures) - 捕获变量
- [递归](functional.md#recursion) - 递归算法

<!-- en: 27c761c8b3 -->
### 实际用例

- [脚本与命令行](scripting.md) - 命令行参数、执行进程、文件读写
- [JSON 与 HTTP](json-http.md) - 解析 JSON/YAML、HTTP 客户端基础
- [异步与并发](async.md) - Future、异步组合、do 记法
- [错误处理](error-handling.md) - Option、Result、验证模式

<!-- en: cc749e2e5d -->
## 运行示例

<!-- en: 428f5d09ae -->
### 使用脚本运行器

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### 编译并运行

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` 中的语句会成为类 `HelloMain`。`onion.jar` 在安装 Onion 的目录中。在 Windows 上，请用 `;` 代替 `:`。

<!-- en: 1a6edeabfd -->
## 示例索引

| 文件 | 说明 | 涉及的主题 |
|------|-------------|----------------|
| `Hello.on` | Hello World | 基本输入输出 |
| `Array.on` | 数组操作 | 数组、循环 |
| `StringCat.on` | 字符串拼接 | 字符串、数组 |
| `ReadLine.on` | 用户输入 | 输入输出、字符串 |
| `List.on` | 动态列表 | ArrayList、`<<` 运算符 |
| `Foreach.on` | foreach 循环 | 迭代、集合 |
| `Match.on` | 模式匹配 | `match` 表达式 |
| `LineFilter.on` | 用 lambda 过滤 | Lambda、闭包 |
| `LineCounter.on` | 文件处理 | 递归、输入输出 |
| `Factorial.on` | 递归 | 递归函数 |
| `Primes.on` | 埃拉托斯特尼筛法与质因数分解 | 布尔数组、for/while 循环 |
| `Delegation.on` | 委托模式 | 接口、forward |
| `Calculator.on` | 图形界面计算器 | Swing、事件处理 |
| `Bean.on` | JavaBean 模式 | 序列化、getter/setter |
| `OrderReport.on` | 较大的数据管道 | 记录、枚举、集合管道 |
| `DeptReport.on` | CSV 分组与聚合管道 | Csv、记录、`groupBy`、Stats |
| `ExprEval.on` | 表达式求值器 | 接口、多态 |
| `AdtExpr.on` | 用 ADT 枚举实现的表达式求值器 | `enum` 的 `case`、`match`、穷尽性检查 |
| `StatsApp.on` | 统计处理 | 泛型、扩展方法 |
| `TodoManager.on` | 任务管理器 | 记录、枚举、扩展方法 |
| `ShapeProcessor.on` | 几何图形 | 继承、扩展方法 |
| `TextAnalyzer.on` | 文本统计 | String/List 的扩展方法 |
| `WordStats.on` | 单词频率统计 | 字符串、`countBy`、记录 |
| `LogSummary.on` | 从 shape 出发的日志分析 | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | 命令行加配置文件 | Args、YAML、`derive!(Yaml)` |
| `JsonApiClient.on` | JSON 加 HTTP 客户端 | Http、Json、记录 |
| `AsyncDownloader.on` | 并发的 Future | Future、do 记法 |
| `ShellPipeline.on` | Shell 进程管道 | Proc、文件读写 |
| `ResultValidation.on` | 带错误信息的验证 | Option、Result |
| `StaticImports.on` | 导入静态方法 | `import { Class::method }` |
| `UnitConverter.on` | 命令行单位换算器 | 扩展方法、Args |
| `SetOperations.on` | 集合运算 | `Set` 的方法（并集、交集、差集） |
| `PrimitivePredicate.on` | 用基本类型的谓词过滤 | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | 使用基本类型的 Java 函数式接口 | 带基本类型参数的 `Predicate`、`Supplier`、`Function` |
| `SortWithPrimitiveComparator.on` | 用基本类型的比较器排序 | `java.util.Comparator[Int]`、基本类型 lambda 的桥接 |
| `CollectionUtilities.on` | 映射/列表的实用功能 | `Map` 的方法（`mapValues`）、自定义排序 |
| `FizzBuzz.on` | 经典的 FizzBuzz | 循环、取模、条件 |
| `Fibonacci.on` | 递归与迭代的斐波那契数列 | 递归、循环、`Timing` |
| `DataClass.on` | 记录的 `equals`/`hashCode`/`copy` 演示 | 记录、`toString`、`copy` |
| `Bidirectional.on` | 一个记录，所有方向 | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | 解析 CSV 表头并聚合 | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | 手动解析命令行参数 | `onion.Args` |
| `FileWordCounter.on` | 统计文件中的单词数 | 文件读写、`BufferedReader` |
| `Generics.on` | 泛型的 Box 类 | 泛型类、类型参数 |
| `PairSample.on` | 泛型的 Pair 类 | 泛型类、多个类型参数 |
| `Extension.on` | 为内置类型添加扩展方法 | `extension` 块 |
| `NullSafety.on` | 可空类型与安全访问 | `T?`、`?.` 安全调用运算符 |
| `ValVarInference.on` | `val`/`var` 的类型推断 | 局部类型推断、可变与不可变 |
| `PrimitivePrint.on` | 打印基本类型 | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | 函数类型的参数 | 函数类型、lambda |
| `JavaCollectionsSample.on` | 与 Java 集合互操作 | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | 与 Java 泛型互操作 | `java.util.ArrayList[String]` |
| `GuessNumber.on` | 猜数字游戏 | `BufferedReader`、控制流 |
| `TodoApp.on` | 交互式命令行待办列表 | `ArrayList`、控制台输入输出 |
| `HttpJsonClient.on` | HTTP 加 JSON 客户端 | `onion.Http` |
| `RegexLogParser.on` | 解析日志行 | `re"..."` 正则匹配模式 |
| `RecordLaws.on` | 编译时检查的记录规则 | `static def` 上的 `ensures result` |
| `SchemePrefix.on` | 用户自定义的带前缀字面量 | `prefix"..."` 原始字符串字面量 |
| `ShapeFirst.on` | 从 shape 出发的脚本编程之旅 | `re"..."`、管道、do 记法、自动命令行 |
| `FixedWidthDemo.on` | 用户编写的 `Shape` 实例 | `onion.Shape`、Outcome/Defect、`printable` |
| `JsonYamlShapeDemo.on` | 记录上具名的 JSON/YAML shape | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | 无损编辑配置 | Lens、`Residue`、保留注释和顺序 |
| `BrokenLogDemo.on` | 允许部分失败的日志解析 | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | 由 `tool` 声明派生的命令行程序 | `tool`、能力、`--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | zip 压缩、解压与 gzip 往返 | `onion.Archive` |

<!-- en: 64374b13fb -->
## 学习路线

<!-- en: 352073fab0 -->
### 初级

1. 从 `Hello.on` 开始 - 基本语法
2. 试试 `Array.on` - 数据结构
3. 看看 `Foreach.on` - 迭代

<!-- en: 339f59edb9 -->
### 中级

1. 学习 `Factorial.on` - 递归
2. 学习 `LineFilter.on` - Lambda
3. 阅读 `Bean.on` - 面向对象模式
4. 试试 `UnitConverter.on` - 扩展方法与命令行参数

<!-- en: 750008ab2d -->
### 高级

1. 分析 `Calculator.on` - 图形界面编程
2. 理解 `Delegation.on` - 设计模式
3. 研究 `LineCounter.on` - 文件处理

<!-- en: 5c60492c7e -->
### 实用

1. `ConfigApp.on` - 编写由命令行驱动的配置加载器
2. `JsonApiClient.on` - 解析 JSON 并调用 HTTP API
3. `AsyncDownloader.on` - 并发执行任务
4. `ShellPipeline.on` - 编排 shell 命令
5. `ResultValidation.on` - 以函数式方式处理错误

<!-- en: f428f63719 -->
## 下一步

- [基础程序](basic.md) - 简单的程序
- [面向对象示例](oop.md) - 面向对象的代码
- [函数式编程](functional.md) - 函数式编程
- [脚本与命令行](scripting.md) - 命令行与流程自动化
- [JSON 与 HTTP](json-http.md) - 网络与数据格式
- [异步与并发](async.md) - 并发编程
- [错误处理](error-handling.md) - 验证与错误

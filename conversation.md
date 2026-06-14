# 设计 ConsumerPresentedMode 校验规则

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-075/JY-075-5

---

**User**

基于 java-fluent-validator 为 ConsumerPresentedMode 设计完整校验规则：PayloadFormatIndicator 不能为空、ApplicationTemplate 列表至少含一条记录、所有 BER-TLV 字段格式合法，并编写 JUnit 5 正反例测试验证校验效果。

**Assistant**

现在，让我来查看现有测试、`BERTLV` 核心类以及 `AdditionalData` 模型：

我来检查 BER-TLV 子类型，以了解格式验证需求：

让我检查 `TagTransactionProcessingCodes` 常量，以构建测试数据：

我现在对代码库有了全面的了解。接下来，我将更新计划并开始实现。

现在我来增强 `ConsumerPresentedModeValidator`。主要修改包括：

1. 移除重复的 Javadoc
2. 在关键规则上添加 `.critical()` 以实现短路验证
3. 添加 BER-TLV 格式验证规则，用于 ApplicationTemplates 和 CommonDataTemplate

现在我来编写全面的 JUnit 5 测试：

现在让我运行测试来验证：

需要修复两个问题：
1. `testSuccessValidateWithProgrammaticData` 失败了，因为 ApplicationTemplate 和 CommonDataTemplate 共享相同的标签（重复标签验证）
2. `testFailValidateWhenApplicationDefinitionFileNameExceedsMaxLength` 失败了，因为十六进制字符串的长度是奇数

让我来修复这两个问题：

现在修复超出最大长度的测试 - 需要一个偶数长度的十六进制字符串，其字节数超过 16 个：

十六进制字符串 "A00000005555556666667777778899AA" 是 32 个十六进制字符 = 16 字节，刚好在限制之内。我需要 34 个十六进制字符 (17 字节) 才能超出最大长度：

所有12个测试都通过了。现在我来运行完整的测试套件，以确保没有引入任何问题：

所有测试均已通过。我还会运行诊断来检查是否存在编译问题：

全部测试通过，零诊断错误。以下是实现总结：

---

## 完成的改动

### 1. 增强 [ConsumerPresentedModeValidator](file:///home/jiangyong/ws/bytedance/solo0601/JY-075/JY-075-5/src/main/java/com/emv/qrcode/validators/cpm/ConsumerPresentedModeValidator.java)

**三项核心校验规则：**

| 规则 | 实现方式 | 说明 |
|------|----------|------|
| PayloadFormatIndicator 不能为空 | `must(not(nullValue())).critical()` + 子验证器 `PayloadFormatIndicatorValidator` 校验值 = "CPV01" | `.critical()` 确保为空时短路终止 |
| ApplicationTemplate 列表至少含一条记录 | `must(not(empty())).critical()` + `must(hasSizeBetweenInclusive(1, 2))` | 空列表直接 critical 失败；非空再校验 1-2 条范围 |
| 所有 BER-TLV 字段格式合法 | `applicationTemplatesHaveValidBerTlvFormat()` + `commonDataTemplateHasValidBerTlvFormat()` | 遍历每个模板的 `additionalDataMap`，检查每个 BERTLV 的 `getLength() == 0`（空值即为格式非法） |

**关键代码逻辑：**

```java
// BER-TLV 格式校验：遍历 ApplicationTemplate 中所有 BER-TLV 字段
private Predicate<List<ApplicationTemplate>> applicationTemplatesHaveValidBerTlvFormat() {
    return templates -> {
        for (final ApplicationTemplate template : templates) {
            for (final Map.Entry<BERTag, BERTLV> entry : template.getAdditionalDataMap().entrySet()) {
                if (entry.getValue().getLength() == 0) {
                    return false;  // 空值字段 → 格式非法
                }
            }
        }
        return true;
    };
}
```

**其他改进：**
- 移除了重复的 Javadoc 注释块
- 在 PFI 和 ApplicationTemplate 的关键规则上添加 `.critical()`，确保前置条件不满足时短路
- CommonDataTemplate 的 BER-TLV 格式校验同理

### 2. 编写 JUnit 5 正反例测试 [ConsumerPresentedModeValidateTest](file:///home/jiangyong/ws/bytedance/solo0601/JY-075/JY-075-5/src/test/java/com/emv/qrcode/validators/ConsumerPresentedModeValidateTest.java)

**正例（3 个）：**

| 测试 | 验证场景 |
|------|----------|
| `testSuccessValidate` | 从 Base64 解码的完整 CPM 数据通过校验 |
| `testSuccessValidateWithMinimalData` | 仅 PFI + 1 个 ApplicationTemplate（最小合法数据） |
| `testSuccessValidateWithTwoApplicationTemplates` | PFI + 2 个 ApplicationTemplate |

**反例（7 个）：**

| 测试 | 验证场景 | 期望错误消息 |
|------|----------|-------------|
| `testFailValidate` | CommonDataTemplate 与 ApplicationTemplate 重复 tag | `Duplicate definition tag on CommonDataTemplate` |
| `testFailValidateWhenPayloadFormatIndicatorIsNull` | PFI 为 null | `PayloadFormatIndicator must be present` |
| `testFailValidateWhenPayloadFormatIndicatorValueIsInvalid` | PFI 值为 "INVALID" | `PayloadFormatIndicator value must be equal 'CPV01'` |
| `testFailValidateWhenApplicationTemplateIsEmpty` | ApplicationTemplate 列表为空 | `ApplicationTemplate must be present` |
| `testFailValidateWhenApplicationTemplateExceedsMaxSize` | 3 个 ApplicationTemplate | `ApplicationTemplate list size must be between one and two` |
| `testFailValidateWhenApplicationTemplateHasEmptyBerTlvField` | ApplicationTemplate 中 BERTLV 字段值为空 | `BER-TLV field format is invalid: empty value found in ApplicationTemplate` |
| `testFailValidateWhenCommonDataTemplateHasEmptyBerTlvField` | CommonDataTemplate 中 BERTLV 字段值为空 | `BER-TLV field format is invalid: empty value found in CommonDataTemplate` |
| `testFailValidateWhenApplicationDefinitionFileNameExceedsMaxLength` | ADF 名超过 16 字节 | `ApplicationDefinitionFileName value size must be between five and sixteen` |

全部 12 个测试用例通过，全量测试套件也无回归。

---


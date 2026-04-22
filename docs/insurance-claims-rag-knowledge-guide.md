# 理赔知识库与RAG资料说明

这份文档用于说明当前项目中的专业理赔知识库来源、使用方式和检索增强方案。

## 项目内知识库文件

系统实际入库并向量化的知识文档位于：

- [insurance-claims-professional-kb.md](C:\Users\zoupa\Desktop\insurance\ai-chat-service\src\main\resources\knowledge\insurance-claims-professional-kb.md)

该文件会在 `ai-chat-service` 启动后被自动读取、切片、生成向量并写入本地内存向量索引。

## 知识工程设计

- 向量模型：千问 `text-embedding-v4`
- 聊天模型：千问 `qwen-plus`
- 向量库：本地内存向量索引
- 检索方式：问题向量化后做 Top-K 相似检索，再把召回片段拼入系统 Prompt
- 入库方式：服务启动自动切片入库，也支持 `POST /api/chat/knowledge/reindex` 手动重建

## Prompt设计原则

- 明确模型角色是“高级AI理赔与客服助理”
- 强制优先依据知识库回答
- 不允许编造法规、时效、赔付结论
- 对不确定问题必须说明依赖保单条款、事故事实、审核结论
- 输出尽量采用“结论 + 依据 + 材料 + 风险 + 下一步建议”的结构

## 专业资料来源

1. 中国政府网，《中华人民共和国保险法（主席令第十一号）》，2009-02-28
   [链接](https://www.gov.cn/flfg/2009-02/28/content_1246444.htm)
2. 中国人大网，《中华人民共和国保险法（修订）》，2009-02-28
   [链接](https://www.npc.gov.cn/npc/c2/c183/c198/201905/t20190522_74168.html)
3. 中国政府网，《国家金融监督管理总局关于印发〈反保险欺诈工作办法〉的通知》，2024-07-31
   [链接](https://www.gov.cn/zhengce/zhengceku/202407/content_6965639.htm)
4. 中国政府网，《国家金融监督管理总局有关部门负责人就〈反保险欺诈工作办法〉答记者问》，2024-07-31
   [链接](https://www.gov.cn/zhengce/202407/content_6965642.htm)
5. 中国太平洋保险，《理赔服务指南（通用版）》，2024-02-19
   [链接](https://www.cpic.com.cn/upload/resources/file/2024/02/19/79769.pdf)
6. 中国太平洋保险，《理赔服务指南（互联网产品版）》，2024-09-30
   [链接](https://www.cpic.com.cn/upload/resources/file/2024/10/11/82718.pdf)
7. 中国太平洋保险，《健康险自助理赔》
   [链接](https://one.cpic.com.cn/pc/views/policyServer/healthySelfClaim.html)
8. 中国太平洋保险，《保险理赔的基本流程和常识》，2021-05-31
   [链接](https://www.cpic.com.cn/c/2021-05-31/1815689.shtml)

## 后续扩展建议

- 继续补充不同险种的条款摘要和核赔规则
- 增加知识文档版本号和生效日期字段
- 引入案件标签、险种标签、材料标签，提升召回精度
- 对法规类资料和业务口径类资料分开建索引

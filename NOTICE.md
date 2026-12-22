# Upstream notice

本示例参考并抽取了 [macrozheng/mall-swarm](https://github.com/macrozheng/mall-swarm)
commit `04c442fe318356bae4445a109dde7af297ce1e84` 中以下设计：

- `mall-portal` 的 `OmsPortalOrderServiceImpl`：下单、锁定库存、发送延迟消息。
- `mall-portal` 的 `RabbitMqConfig`、`CancelOrderSender`：RabbitMQ 队列与可靠消息思路。
- `mall-portal` 的 `RedisServiceImpl`：Redis 缓存能力。

上游项目使用 Apache License 2.0。本目录是面向教学的最小复现，不是 mall-swarm 的完整替代品。

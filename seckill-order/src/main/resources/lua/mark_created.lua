-- 数据库事务已经提交后调用。允许从 PROCESSING/PENDING/缺失状态进入 ORDER_CREATED。
-- KEYS: 1 state, 2 payload, 3 fingerprint, 4 pending zset, 5 result orderNo
-- ARGV: requestId, orderNo

local state = redis.call('GET', KEYS[1])
if state == 'FAILED' then
    return 0
end

redis.call('SET', KEYS[1], 'ORDER_CREATED')
redis.call('SET', KEYS[5], ARGV[2])
-- 保留 fingerprint，成功后的重复 requestId 才能返回同一结果而不是参数冲突。
redis.call('DEL', KEYS[2])
redis.call('ZREM', KEYS[4], ARGV[1])
return 1


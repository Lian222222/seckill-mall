-- 给到期的 PENDING 记录续一个租约；多个 API 实例中只有一个能拿到 payload。
-- KEYS: 1 pending zset, 2 request state, 3 payload
-- ARGV: requestId, cutoffMillis, nowMillis

if redis.call('GET', KEYS[2]) ~= 'PENDING' then
    redis.call('ZREM', KEYS[1], ARGV[1])
    return nil
end

local score = redis.call('ZSCORE', KEYS[1], ARGV[1])
if not score or tonumber(score) > tonumber(ARGV[2]) then
    return nil
end

local payload = redis.call('GET', KEYS[3])
if not payload then
    redis.call('ZREM', KEYS[1], ARGV[1])
    return nil
end

redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1])
return payload

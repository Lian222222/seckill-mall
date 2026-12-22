-- 只补偿仍为 PENDING 的预扣，天然幂等。
-- KEYS: 1 state, 2 fingerprint, 3 payload, 4 stock, 5 user quantity, 6 pending zset
-- ARGV: requestId, quantity

if redis.call('GET', KEYS[1]) ~= 'PENDING' then
    return 0
end

local quantity = tonumber(ARGV[2])
local stockValue = redis.call('GET', KEYS[4])
if not stockValue then
    -- 缓存已丢失时不猜测库存，直接把请求终结，避免凭空增加库存。
    redis.call('SET', KEYS[1], 'FAILED')
    redis.call('DEL', KEYS[3])
    redis.call('ZREM', KEYS[6], ARGV[1])
    return 2
end

redis.call('INCRBY', KEYS[4], quantity)
local bought = tonumber(redis.call('GET', KEYS[5]) or '0') - quantity
if bought <= 0 then
    redis.call('DEL', KEYS[5])
else
    redis.call('SET', KEYS[5], bought)
end

redis.call('SET', KEYS[1], 'FAILED')
redis.call('DEL', KEYS[3])
redis.call('ZREM', KEYS[6], ARGV[1])
return 1


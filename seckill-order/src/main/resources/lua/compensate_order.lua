-- 仅供死信流程在确认 MySQL 无订单后调用；同样保护为幂等。
-- KEYS: 1 state, 2 payload, 3 fingerprint, 4 stock, 5 user quantity, 6 pending zset
-- ARGV: requestId, quantity

local state = redis.call('GET', KEYS[1])
if state ~= 'PENDING' and state ~= 'PROCESSING' then
    return 0
end

local stockValue = redis.call('GET', KEYS[4])
if not stockValue then
    redis.call('SET', KEYS[1], 'FAILED')
    redis.call('DEL', KEYS[2])
    redis.call('ZREM', KEYS[6], ARGV[1])
    return 2
end

local quantity = tonumber(ARGV[2])
redis.call('INCRBY', KEYS[4], quantity)
local bought = tonumber(redis.call('GET', KEYS[5]) or '0') - quantity
if bought <= 0 then
    redis.call('DEL', KEYS[5])
else
    redis.call('SET', KEYS[5], bought)
end

redis.call('SET', KEYS[1], 'FAILED')
redis.call('DEL', KEYS[2])
redis.call('ZREM', KEYS[6], ARGV[1])
return 1

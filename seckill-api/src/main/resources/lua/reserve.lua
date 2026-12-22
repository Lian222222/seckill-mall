-- KEYS:
-- 1 request state, 2 request fingerprint, 3 serialized MQ payload,
-- 4 Redis stock, 5 user's reserved quantity, 6 per-user limit, 7 pending-delivery zset, 8 request owner
-- ARGV: requestId, fingerprint, quantity, nowMillis, payload, userId

local existing = redis.call('GET', KEYS[1])
if existing then
    if redis.call('GET', KEYS[2]) ~= ARGV[2] then
        return '-4|IDEMPOTENCY_CONFLICT|0'
    end
    local currentStock = redis.call('GET', KEYS[4])
    local remaining = 0
    if currentStock then
        remaining = tonumber(currentStock)
    end
    return '1|' .. existing .. '|' .. remaining
end

local stockValue = redis.call('GET', KEYS[4])
local limitValue = redis.call('GET', KEYS[6])
if not stockValue or not limitValue then
    return '-3|NOT_READY|0'
end

local stock = tonumber(stockValue)
local limit = tonumber(limitValue)
local quantity = tonumber(ARGV[3])

-- 初始化器把关闭的活动写成 -1。
if limit <= 0 then
    return '-3|NOT_READY|0'
end
if stock < quantity then
    return '-1|SOLD_OUT|' .. stock
end

local bought = tonumber(redis.call('GET', KEYS[5]) or '0')
if bought + quantity > limit then
    return '-2|LIMIT_EXCEEDED|' .. stock
end

redis.call('DECRBY', KEYS[4], quantity)
redis.call('INCRBY', KEYS[5], quantity)
redis.call('SET', KEYS[1], 'PENDING')
redis.call('SET', KEYS[2], ARGV[2])
redis.call('SET', KEYS[3], ARGV[5])
redis.call('SET', KEYS[8], ARGV[6])
redis.call('ZADD', KEYS[7], ARGV[4], ARGV[1])

return '0|PENDING|' .. (stock - quantity)


-- 取消订单后的 Redis 库存释放，可被定时任务重复调用。
-- KEYS: 1 request state, 2 stock, 3 user reserved quantity, 4 result orderNo
-- ARGV: requestId, orderNo, quantity

local state = redis.call('GET', KEYS[1])
if state == 'CANCELLED' then
    return 0
end

local stock = redis.call('GET', KEYS[2])
if not stock then
    return -1
end

-- Redis 曾经丢失时，数据库初始化已经按可售余额恢复库存，这里只补状态，不能重复加库存。
if not state then
    redis.call('SET', KEYS[1], 'CANCELLED')
    redis.call('SET', KEYS[4], ARGV[2])
    return 2
end

-- 已由补偿流程加过库存的失败请求，不再重复返还。
if state == 'FAILED' then
    redis.call('SET', KEYS[1], 'CANCELLED')
    redis.call('SET', KEYS[4], ARGV[2])
    return 0
end

local quantity = tonumber(ARGV[3])
redis.call('INCRBY', KEYS[2], quantity)
local bought = tonumber(redis.call('GET', KEYS[3]) or '0') - quantity
if bought <= 0 then
    redis.call('DEL', KEYS[3])
else
    redis.call('SET', KEYS[3], bought)
end
redis.call('SET', KEYS[1], 'CANCELLED')
redis.call('SET', KEYS[4], ARGV[2])
return 1

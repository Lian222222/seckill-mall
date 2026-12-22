-- KEYS[1] = request state
-- 返回 1 表示可以处理，0 表示已成功，-1 表示已补偿/终止。

local state = redis.call('GET', KEYS[1])
if state == 'ORDER_CREATED' then
    return 0
end
if state == 'FAILED' then
    return -1
end

-- PENDING、已经处理中的消息，以及 Redis 丢失后的消息，都允许进入幂等的数据库事务。
redis.call('SET', KEYS[1], 'PROCESSING')
return 1


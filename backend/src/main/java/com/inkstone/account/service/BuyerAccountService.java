package com.inkstone.account.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.inkstone.account.domain.Buyer;
import com.inkstone.account.mapper.BuyerMapper;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.text.CodePoints;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 买家本人资料（REQ-001 规则 6，API-007 / 008）。 */
@Service
public class BuyerAccountService {

    private final BuyerMapper buyerMapper;
    private final Clock clock;

    public BuyerAccountService(BuyerMapper buyerMapper, Clock clock) {
        this.buyerMapper = buyerMapper;
        this.clock = clock;
    }

    public Buyer get(long buyerId) {
        Buyer buyer = buyerMapper.selectById(buyerId);
        if (buyer == null) {
            throw new IllegalStateException("acc_buyer missing row: " + buyerId);
        }
        return buyer;
    }

    /**
     * 修改昵称；长度已由请求对象校验，保存去除首尾空白后的值。
     *
     * @throws BizException 40001 昵称中间含换行或控制字符
     */
    @Transactional(rollbackFor = Exception.class)
    public Buyer updateNickname(long buyerId, String nickname) {
        String stripped = CodePoints.strip(nickname);
        if (stripped.codePoints().anyMatch(BuyerAccountService::isLineBreakOrControl)) {
            throw BizException.invalidField("nickname", FieldErrorItem.INVALID, "昵称不能包含换行或控制字符");
        }
        buyerMapper.update(new LambdaUpdateWrapper<Buyer>()
                .set(Buyer::getNickname, stripped)
                .set(Buyer::getUpdatedAt, LocalDateTime.now(clock))
                .eq(Buyer::getId, buyerId));
        return get(buyerId);
    }

    private static boolean isLineBreakOrControl(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.CONTROL || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR;
    }
}

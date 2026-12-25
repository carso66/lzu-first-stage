package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.config.UserContextHolder;
import com.xingyun.training.user.application.facade.domain.AccountDomainFacade;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.domain.aggregate.account.root.Account;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import com.xingyun.training.user.domain.service.BuyerDomainService;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * <p> @description 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class BuyerQueryFacadeImpl implements BuyerQueryFacade {

    private final BuyerDomainFacade buyerDomainFacade;
    /** 独立读取真实账号，避免只信任买家聚合内嵌或 Token 中的旧账号快照。 */
    private final AccountDomainFacade accountDomainFacade;

    /** 由 Query 协调两个聚合的领域门面，避免领域门面之间互相调用。 */
    public BuyerQueryFacadeImpl(BuyerDomainFacade buyerDomainFacade,
                                AccountDomainFacade accountDomainFacade) {
        this.buyerDomainFacade = buyerDomainFacade;
        this.accountDomainFacade = accountDomainFacade;
    }

    /**
     * 当前有效买家：登录账号 -> 实时账号和买家档案 -> 领域校验 -> 买家信息响应。
     * 每次调用重新取数；不接受外部指定账号，也不把买家主键当账号编号。
     */
    @Override
    public BuyerResponse current() {
        UserContext current = UserContextHolder.get();
        if (current == null || current.getAccountId() == null) {
            throw new BizException(UserServiceErrorCode.UNAUTHORIZED);
        }
        Long accountId = current.getAccountId();

        Account account;
        Buyer buyer;
        try {
            account = accountDomainFacade.getById(accountId);
            buyer = buyerDomainFacade.getByAccountId(accountId);
        } catch (BizException exception) {
            // 只收敛“身份缺失”为本接口的 403；原详情接口仍保持自己的 404，其他异常不吞掉。
            if (exception.getCode() == UserServiceErrorCode.ACCOUNT_NOT_FOUND.getCode()
                    || exception.getCode() == UserServiceErrorCode.BUYER_NOT_FOUND.getCode()) {
                throw new BizException(UserServiceErrorCode.FORBIDDEN);
            }
            throw exception;
        }

        // 账号须与本次登录身份一致；之后由领域规则检查角色、启用状态及账号-买家关联完整性。
        if (account != null && !Objects.equals(accountId, account.getId())) {
            throw new BizException(UserServiceErrorCode.FORBIDDEN);
        }
        BuyerDomainService.assertEffective(account, buyer);
        return BuyerConverter.INSTANCE.toResponse(buyer);
    }

    /** 按买家 id 查询详情。 */
    @Override
    public BuyerResponse detail(Long buyerId) {
        return BuyerConverter.INSTANCE.toResponse(buyerDomainFacade.getById(buyerId));
    }

    /** 分页查询。 */
    @Override
    public PageResult<BuyerResponse> page(int page, int size, String keyword, Integer status) {
        // TODO 第一周作业：参考 AccountQueryFacadeImpl.page（实现后）
        PageResult<Buyer> result = buyerDomainFacade.page(page, size, keyword, status);  // 调用 DomainFacade 获取分页数据（泛型<>:就是把类型当作参数，让同一个类/方法能安全地处理不同类型的数据。）
        List<BuyerResponse> list = result.getList().stream()
                .map(BuyerConverter.INSTANCE::toResponse)
                .toList();  // 实体列表 --> 响应对象列表
        return PageResult.of(list, result.getTotal(), result.getPage(), result.getSize());  // 组装返回分页结果
//        throw new BizException(UserServiceErrorCode.TODO_NOT_IMPLEMENTED);  // 执行这句抛出异常（分页功能还没实现的意思）
    }
}

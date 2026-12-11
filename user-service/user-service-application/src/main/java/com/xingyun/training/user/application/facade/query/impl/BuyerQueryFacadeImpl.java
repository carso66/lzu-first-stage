package com.xingyun.training.user.application.facade.query.impl;

import com.xingyun.training.user.application.converter.BuyerConverter;
import com.xingyun.training.user.application.facade.domain.BuyerDomainFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.domain.aggregate.buyer.root.Buyer;
import java.util.List;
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

    public BuyerQueryFacadeImpl(BuyerDomainFacade buyerDomainFacade) {
        this.buyerDomainFacade = buyerDomainFacade;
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

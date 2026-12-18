package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.DomainFacade;
import com.xingyun.training.product.domain.model.product.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductPublishTransaction {
    private final DomainFacade domain;

    public ProductPublishTransaction(DomainFacade domain) {
        this.domain = domain;
    }

    @Transactional
    public Product publish(Product product) {
        return domain.publish(product);
    }
}

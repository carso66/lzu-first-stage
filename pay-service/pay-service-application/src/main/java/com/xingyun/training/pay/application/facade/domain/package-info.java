/**
 * 领域能力门面：供 Cmd/Query 编排层调用的聚合级操作，不是 HTTP/Feign 契约。
 * 返回领域对象而不是 client DTO；实现在第 9 步放入 impl 子包，事务边界见 §4.5 与 D09-A。
 */
package com.xingyun.training.pay.application.facade.domain;

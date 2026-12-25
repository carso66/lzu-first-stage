/**
 * 应用层用例编排入口。
 * cmd/query 仅放同进程用例接口；Controller、VO、Converter 在第 11 步实现。
 * VO 只负责 HTTP 参数校验与映射，Converter（MapStruct）只做字段映射。
 */
package com.xingyun.training.pay.application.facade;

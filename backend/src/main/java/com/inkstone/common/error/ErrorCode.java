package com.inkstone.common.error;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CONTENT_TOO_LARGE;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.http.HttpStatus;

/**
 * 错误码目录：错误码 → HTTP 状态 → 统一文案 → {@code data} 键的唯一来源（api.md 第 2 节、各分册错误码表，R3）。
 *
 * <p>常量名 = 模块 + 含义；码号与 HTTP 状态按 api.md 2.1 / 2.3 分配，预留码不改号。{@code data} 键与 api.md 2.5 逐码一致，
 * 文案中的每个 {@code {占位符}} 都必须是 data 键（{@code ErrorCodeTest} 校验）。
 */
public enum ErrorCode {

    // ---- 通用（api.md 2.2）----
    PARAM_INVALID(40001, BAD_REQUEST, "参数校验失败"),
    REQUEST_FORMAT_INVALID(40002, BAD_REQUEST, "请求格式错误"),
    UNAUTHENTICATED(40101, UNAUTHORIZED, "请先登录"),
    SESSION_EXPIRED(40102, UNAUTHORIZED, "登录已过期，请重新登录"),
    FORBIDDEN(40301, HttpStatus.FORBIDDEN, "无权限访问"),
    MERCHANT_NOT_APPROVED(40302, HttpStatus.FORBIDDEN, "入驻申请审核通过后开通"),
    SHOP_FROZEN(40303, HttpStatus.FORBIDDEN, "店铺已冻结，暂不能使用该功能"),
    NOT_FOUND(40401, HttpStatus.NOT_FOUND, "请求的内容不存在"),
    DATA_CHANGED(40901, CONFLICT, "数据已变化，请刷新后重试"),
    REQUEST_IN_PROGRESS(40902, CONFLICT, "请求正在处理中，请勿重复提交"),
    FILE_TOO_LARGE(41301, CONTENT_TOO_LARGE, "文件过大"),
    TOO_MANY_REQUESTS(42901, HttpStatus.TOO_MANY_REQUESTS, "操作太频繁，请稍后再试"),
    /** {@code failed_step} 仅 API-397（test profile）携带，其他 50000 一律 data: null（api.md 2.5）。 */
    SYSTEM_ERROR(50000, INTERNAL_SERVER_ERROR, "系统繁忙，请稍后重试", "failed_step"),
    SERVICE_UNAVAILABLE(50301, HttpStatus.SERVICE_UNAVAILABLE, "服务暂不可用，请稍后重试"),

    // ---- 10xxx account（api/account.md 第 2 节）----
    ACCOUNT_SMS_TOO_FREQUENT(
            10001, UNPROCESSABLE_CONTENT, "获取验证码太频繁，请 {retry_after_seconds} 秒后再试", "retry_after_seconds"),
    ACCOUNT_SMS_DAILY_LIMIT(10002, UNPROCESSABLE_CONTENT, "今日获取次数已达上限"),
    ACCOUNT_SMS_CODE_WRONG(10003, UNPROCESSABLE_CONTENT, "验证码错误"),
    ACCOUNT_SMS_CODE_EXPIRED(10004, UNPROCESSABLE_CONTENT, "验证码已过期，请重新获取"),
    ACCOUNT_AGREEMENT_REQUIRED(10005, UNPROCESSABLE_CONTENT, "请先阅读并同意用户协议和隐私政策"),
    ACCOUNT_LOGIN_LOCKED(10006, UNPROCESSABLE_CONTENT, "失败次数过多，请 {minutes} 分钟后再试", "locked_until", "minutes"),
    ACCOUNT_PHONE_OR_PASSWORD_WRONG(10007, UNPROCESSABLE_CONTENT, "手机号或密码错误"),
    ACCOUNT_PASSWORD_NOT_SET(10008, UNPROCESSABLE_CONTENT, "该账号未设置密码，请使用验证码登录"),
    ACCOUNT_CREDENTIALS_WRONG(10009, UNPROCESSABLE_CONTENT, "账号或密码错误"),
    ACCOUNT_MERCHANT_NOT_OPENED(10010, UNPROCESSABLE_CONTENT, "该手机号尚未开通商家账号"),
    ACCOUNT_SMS_LOGIN_UNSUPPORTED(10011, UNPROCESSABLE_CONTENT, "当前环境不支持验证码登录"),
    ACCOUNT_PHONE_NOT_REGISTERED(10012, UNPROCESSABLE_CONTENT, "该手机号尚未注册，请使用验证码登录"),
    ACCOUNT_ADDRESS_LIMIT(10101, UNPROCESSABLE_CONTENT, "最多保存 20 个地址", "max"),
    ACCOUNT_ADDRESS_NOT_FOUND(10404, HttpStatus.NOT_FOUND, "地址不存在"),
    ACCOUNT_SMS_SEND_FAILED(10501, HttpStatus.SERVICE_UNAVAILABLE, "验证码发送失败，请稍后重试"),

    // ---- 11xxx shop（api/shop.md 第 2 节）----
    SHOP_PHONE_REGISTERED(11001, UNPROCESSABLE_CONTENT, "该手机号已注册，请直接登录"),
    SHOP_NAME_TAKEN(11002, UNPROCESSABLE_CONTENT, "店铺名称已被使用", "field"),
    SHOP_APPLICATION_PENDING(11003, UNPROCESSABLE_CONTENT, "待审核的申请不能修改，请先撤回"),
    SHOP_APPLICATION_APPROVED(11004, UNPROCESSABLE_CONTENT, "申请已通过，店铺已开通"),
    SHOP_RETURN_ADDRESS_LIMIT(11005, UNPROCESSABLE_CONTENT, "最多保存 5 个退货地址", "max"),
    SHOP_RETURN_ADDRESS_LAST(11006, UNPROCESSABLE_CONTENT, "至少保留 1 个退货地址"),
    SHOP_APPLICATION_INCOMPLETE(11007, UNPROCESSABLE_CONTENT, "入驻资料不完整，请按提示修改", "problems"),
    SHOP_NOT_FOUND(11404, HttpStatus.NOT_FOUND, "店铺不存在"),
    SHOP_APPLICATION_PROCESSED(11409, CONFLICT, "该申请已被处理", "status", "reviewed_at"),
    SHOP_APPLICATION_WITHDRAWN(11410, CONFLICT, "申请已撤回"),

    // ---- 12xxx product（api/product.md 第 2 节）----
    PRODUCT_INCOMPLETE(12001, UNPROCESSABLE_CONTENT, "商品信息不完整，请按提示修改", "problems"),
    PRODUCT_LOCKED_NOT_EDITABLE(12002, UNPROCESSABLE_CONTENT, "商品已被拍下，无法修改"),
    PRODUCT_LOCKED_NOT_DELISTABLE(12003, UNPROCESSABLE_CONTENT, "商品已被拍下，无法下架"),
    PRODUCT_SOLD_DESCRIPTION_ONLY(12004, UNPROCESSABLE_CONTENT, "已售出，只能修改商品描述"),
    PRODUCT_ON_SALE_NOT_DELETABLE(12005, UNPROCESSABLE_CONTENT, "在售商品不能删除，需先下架"),
    PRODUCT_ORDERED_NOT_DELETABLE(12006, UNPROCESSABLE_CONTENT, "已产生订单的商品不能删除"),
    PRODUCT_VIOLATION_NOT_LISTABLE(12007, UNPROCESSABLE_CONTENT, "违规下架的商品需平台解除后才能上架"),
    PRODUCT_VIOLATION_NOT_DELETABLE(12008, UNPROCESSABLE_CONTENT, "违规下架的商品不能删除"),
    PRODUCT_SKU_LIMIT(12009, UNPROCESSABLE_CONTENT, "规格组合最多 50 个", "max", "count"),
    PRODUCT_SPEC_DUPLICATE(12010, UNPROCESSABLE_CONTENT, "规格值重复", "field"),
    PRODUCT_SPEC_IN_USE(12011, UNPROCESSABLE_CONTENT, "该规格存在未完成订单，不能删除，可将库存设为 0", "spec_values", "sku_ids"),
    PRODUCT_STOCK_CHANGED(12012, UNPROCESSABLE_CONTENT, "库存已变化，请刷新后重试", "sku_id", "current_stock"),
    PRODUCT_NOT_FOUND(12404, HttpStatus.NOT_FOUND, "商品不存在"),
    PRODUCT_STATUS_CHANGED(12409, CONFLICT, "商品状态已变化，请刷新后重试", "current_status"),

    // ---- 13xxx culture（api/culture.md 第 2 节）----
    CULTURE_REVISION_EXISTS(13001, UNPROCESSABLE_CONTENT, "已有修订版本，请在该版本上继续编辑", "archive_version_id", "version_no"),
    CULTURE_PRODUCT_IN_VIOLATION(13002, UNPROCESSABLE_CONTENT, "商品违规下架期间不能提交档案"),
    CULTURE_ARCHIVE_INCOMPLETE(13003, UNPROCESSABLE_CONTENT, "档案信息不完整，请按提示修改", "problems"),
    CULTURE_VERSION_PENDING_REVIEW(13004, UNPROCESSABLE_CONTENT, "待审核的版本不能编辑，请先撤回"),
    CULTURE_VERSION_NOT_EDITABLE(13005, UNPROCESSABLE_CONTENT, "该版本不可编辑", "status"),
    CULTURE_ENTRY_TITLE_DUPLICATE(13006, UNPROCESSABLE_CONTENT, "该分类下已存在同名条目", "field"),
    CULTURE_ENTRY_INCOMPLETE(13007, UNPROCESSABLE_CONTENT, "条目信息不完整，请按提示修改", "problems"),
    CULTURE_ENTRY_NOT_DELETABLE(13008, UNPROCESSABLE_CONTENT, "已发布或已下线的条目不能删除，可以下线"),
    CULTURE_NOT_FOUND(13404, HttpStatus.NOT_FOUND, "内容不存在"),
    CULTURE_ARCHIVE_PROCESSED(13409, CONFLICT, "该档案已被处理", "status", "reviewed_at", "reviewer_name"),
    CULTURE_VERSION_WITHDRAWN(13410, CONFLICT, "商家已撤回该版本"),
    CULTURE_ENTRY_STATUS_CHANGED(13411, CONFLICT, "条目状态已变化，请刷新后重试", "status"),

    // ---- 14xxx knowledge（api/guide.md 2.2）----
    KNOWLEDGE_SOURCE_CHANGED(14410, CONFLICT, "该来源已更新或下线"),
    KNOWLEDGE_UNAVAILABLE(14501, HttpStatus.SERVICE_UNAVAILABLE, "文化资料暂时无法获取，请稍后再试"),

    // ---- 15xxx guide（api/guide.md 2.1）----
    GUIDE_TOO_FREQUENT(15001, UNPROCESSABLE_CONTENT, "发送太频繁，请稍后再试"),
    /** 全站限流，该条未发出；与 15501 文案相同但不是同一问题（api.md 1.12）。 */
    GUIDE_SITE_BUSY(15002, UNPROCESSABLE_CONTENT, "导购暂时繁忙，请稍后重试"),
    GUIDE_ANSWER_NOT_FOUND(15401, HttpStatus.NOT_FOUND, "回答不存在"),
    GUIDE_FEEDBACK_NOT_FOUND(15402, HttpStatus.NOT_FOUND, "反馈不存在"),
    GUIDE_SESSION_NOT_FOUND(15404, HttpStatus.NOT_FOUND, "会话不存在"),
    GUIDE_HUMAN_MODE(15410, CONFLICT, "当前已转接商家客服，返回 AI 导购后可继续提问"),
    GUIDE_UNAVAILABLE(15501, HttpStatus.SERVICE_UNAVAILABLE, "导购暂时繁忙，请稍后重试"),

    // ---- 16xxx cs（api/cs.md 第 2 节）----
    CS_SHOP_UNAVAILABLE(16001, UNPROCESSABLE_CONTENT, "该店铺暂时无法接待"),
    CS_ORDER_CARD_NOT_IN_SHOP(16002, UNPROCESSABLE_CONTENT, "订单卡片只能选择本店的订单"),
    CS_PRODUCT_CARD_NOT_IN_SHOP(16003, UNPROCESSABLE_CONTENT, "商品卡片只能选择本店的商品"),
    CS_CONVERSATION_NOT_FOUND(16404, HttpStatus.NOT_FOUND, "会话不存在"),
    CS_MERCHANT_OFFLINE(16410, CONFLICT, "当前为离线状态，请切换为在线后回复"),

    // ---- 17xxx cart（api/trade.md 2.1）----
    CART_FULL(17001, UNPROCESSABLE_CONTENT, "购物车已满（50 件），请先清理"),
    CART_UNIQUE_ALREADY_ADDED(17002, UNPROCESSABLE_CONTENT, "该孤品已在购物车中"),
    CART_STOCK_LIMIT(17003, UNPROCESSABLE_CONTENT, "已达库存上限", "max_quantity"),
    CART_NOT_PURCHASABLE(17004, UNPROCESSABLE_CONTENT, "该商品当前不可购买", "state", "invalid_reason"),
    CART_ITEM_NOT_FOUND(17404, HttpStatus.NOT_FOUND, "购物车商品不存在"),

    // ---- 18xxx trade（api/trade.md 2.2；18001 为 api.md 2.4 预留码）----
    TRADE_CANCEL_REASON_REQUIRED(18001, UNPROCESSABLE_CONTENT, "请选择取消原因"),
    TRADE_UNIQUE_LOCKED(18002, UNPROCESSABLE_CONTENT, "该孤品已被其他买家拍下"),
    TRADE_STOCK_INSUFFICIENT(18003, UNPROCESSABLE_CONTENT, "库存不足，当前仅剩 {available} 件", "available"),
    TRADE_PRICE_CHANGED(18004, UNPROCESSABLE_CONTENT, "价格已变化，当前价格 ¥{current_price}", "current_price"),
    TRADE_PRODUCT_OFF_SHELF(18005, UNPROCESSABLE_CONTENT, "商品已下架"),
    TRADE_PENDING_ORDER_LIMIT(
            18006, UNPROCESSABLE_CONTENT, "您有 {pending_count} 笔待支付订单，请先完成支付或取消", "pending_count", "limit"),
    TRADE_UNIQUE_CONFIRM_REQUIRED(18007, UNPROCESSABLE_CONTENT, "请先勾选确认：该商品不支持七天无理由退货", "unconfirmed_sku_ids"),
    TRADE_ACTIVE_AFTERSALE(18010, UNPROCESSABLE_CONTENT, "订单有进行中的售后，暂不能确认收货"),
    TRADE_ORDER_ITEMS_INVALID(18011, UNPROCESSABLE_CONTENT, "部分商品无法下单，本次未生成任何订单", "problem_items"),
    TRADE_ORDER_NOT_FOUND(18404, HttpStatus.NOT_FOUND, "订单不存在"),
    TRADE_ORDER_STATUS_CHANGED(18409, CONFLICT, "订单状态已变化，请刷新后重试"),
    TRADE_CHECKOUT_EXPIRED(18410, CONFLICT, "确认订单页已失效，请返回重新下单"),
    TRADE_ORDER_PAID(18411, CONFLICT, "订单已支付"),
    TRADE_ORDER_CANCELLED(18412, CONFLICT, "订单已取消"),
    TRADE_ORDER_COMPLETED(18413, CONFLICT, "订单已完成", "complete_method"),

    // ---- 19xxx payment（api/payment.md 第 2 节；19410 文案登记于 api.md 2.4）----
    PAYMENT_ORDERS_NOT_PAYABLE(19003, UNPROCESSABLE_CONTENT, "部分订单当前不可支付，请刷新后重试", "items"),
    PAYMENT_NOT_FOUND(19404, HttpStatus.NOT_FOUND, "支付单不存在"),
    PAYMENT_RECORD_PROCESSED(19409, CONFLICT, "该记录已被处理"),
    PAYMENT_DEADLINE_PASSED(19410, CONFLICT, "支付时间已到"),
    PAYMENT_INVALIDATED(19413, CONFLICT, "支付单已失效，请重新发起支付"),
    PAYMENT_CHANNEL_UNAVAILABLE(19501, HttpStatus.SERVICE_UNAVAILABLE, "支付通道暂不可用，请稍后重试"),
    PAYMENT_METHOD_UNAVAILABLE(19502, HttpStatus.SERVICE_UNAVAILABLE, "该支付方式暂不可用，请选择其他支付方式"),

    // ---- 20xxx fulfillment（api/fulfillment.md 第 2 节）----
    FULFILLMENT_PENDING_REFUND(20002, UNPROCESSABLE_CONTENT, "该订单有待处理的退款申请，请先处理售后"),
    FULFILLMENT_SHIPMENT_UNCHANGED(20003, UNPROCESSABLE_CONTENT, "物流信息未修改"),
    FULFILLMENT_ALREADY_SHIPPED(20410, CONFLICT, "订单已发货"),
    FULFILLMENT_ORDER_CLOSED(20411, CONFLICT, "订单已关闭，不能发货"),
    FULFILLMENT_ORDER_COMPLETED(20412, CONFLICT, "订单已确认收货，不能修改物流信息"),
    FULFILLMENT_TRACE_UNAVAILABLE(20501, HttpStatus.SERVICE_UNAVAILABLE, "物流信息暂时无法获取"),

    // ---- 21xxx aftersale（api/aftersale.md 第 2 节；21001 / 21002 为 api.md 2.4 预留码）----
    AFTERSALE_REASON_NOT_QUALITY(21001, UNPROCESSABLE_CONTENT, "该商品不支持七天无理由退货，请选择商品质量相关原因"),
    AFTERSALE_REASON_NOT_BEFORE_SHIPMENT(21002, UNPROCESSABLE_CONTENT, "该原因不适用于发货前退款"),
    AFTERSALE_BEFORE_SHIPMENT_FULL_ONLY(21003, UNPROCESSABLE_CONTENT, "发货前退款只能全额退款"),
    AFTERSALE_AMOUNT_EXCEEDED(21004, UNPROCESSABLE_CONTENT, "退款金额不能超过 ¥{max_amount}", "max_amount"),
    AFTERSALE_QTY_OUT_OF_RANGE(21005, UNPROCESSABLE_CONTENT, "退款件数需为 1–{max_qty} 件", "max_qty"),
    AFTERSALE_EVIDENCE_REQUIRED(21006, UNPROCESSABLE_CONTENT, "请上传至少 1 张凭证"),
    AFTERSALE_APPLY_LIMIT(21007, UNPROCESSABLE_CONTENT, "该商品售后申请次数已达上限"),
    AFTERSALE_PERIOD_EXPIRED(21008, UNPROCESSABLE_CONTENT, "已超过售后期"),
    AFTERSALE_IN_PROGRESS(21009, UNPROCESSABLE_CONTENT, "售后处理中", "active_aftersale_no"),
    AFTERSALE_ORDER_STATUS_INVALID(21010, UNPROCESSABLE_CONTENT, "当前订单状态不能申请售后"),
    AFTERSALE_TYPE_NOT_ALLOWED(21011, UNPROCESSABLE_CONTENT, "当前订单状态不能选择该售后类型"),
    AFTERSALE_FULLY_REFUNDED(21012, UNPROCESSABLE_CONTENT, "该商品已全部退款"),
    AFTERSALE_RETURN_DEADLINE_PASSED(21013, UNPROCESSABLE_CONTENT, "已超过寄回期限"),
    AFTERSALE_HANDLE_DEADLINE_PASSED(21014, UNPROCESSABLE_CONTENT, "已超过处理时限，系统正在自动处理"),
    AFTERSALE_RETURN_ADDRESS_INVALID(21015, UNPROCESSABLE_CONTENT, "退货地址不存在，请重新选择"),
    AFTERSALE_ORIGINAL_INVALID(21016, UNPROCESSABLE_CONTENT, "原售后单不能用于重新申请"),
    AFTERSALE_NOT_FOUND(21404, HttpStatus.NOT_FOUND, "售后单不存在"),
    AFTERSALE_STATUS_CHANGED(21409, CONFLICT, "售后单状态已变化，请刷新后重试"),
    AFTERSALE_CANCELLED_BY_BUYER(21410, CONFLICT, "买家已撤销该申请"),
    AFTERSALE_HANDLED_BY_MERCHANT(21411, CONFLICT, "商家已处理该申请"),

    // ---- 22xxx settlement（api/settlement.md 第 2 节）----
    SETTLEMENT_NOT_SETTLEABLE(22001, UNPROCESSABLE_CONTENT, "仅「可结算」的记录可以结算", "record_nos"),
    SETTLEMENT_SHOP_FROZEN(22002, UNPROCESSABLE_CONTENT, "店铺已冻结，暂停结算", "shop_ids"),
    SETTLEMENT_RECORD_NOT_FOUND(22404, HttpStatus.NOT_FOUND, "记录不存在"),
    SETTLEMENT_PARTIALLY_SETTLED(22409, CONFLICT, "部分记录已被结算", "record_nos"),

    // ---- 23xxx supervise（api/supervise.md 第 2 节）----
    SUPERVISE_SHOP_ALREADY_FROZEN(23410, CONFLICT, "店铺已冻结"),
    SUPERVISE_SHOP_NOT_FROZEN(23411, CONFLICT, "店铺未冻结"),
    SUPERVISE_PRODUCT_NOT_VIOLATABLE(23412, CONFLICT, "该商品当前状态不能违规下架"),
    SUPERVISE_PRODUCT_ALREADY_VIOLATED(23413, CONFLICT, "该商品已违规下架"),
    SUPERVISE_PRODUCT_NOT_VIOLATED(23414, CONFLICT, "该商品未处于违规下架状态"),

    // ---- 24xxx message（api/message.md 第 2 节）----
    MESSAGE_NOT_FOUND(24404, HttpStatus.NOT_FOUND, "消息不存在"),

    // ---- 25xxx system 业务参数（api/system.md 2.1）----
    SYSTEM_PARAM_OUT_OF_RANGE(
            25001,
            UNPROCESSABLE_CONTENT,
            "{name}需在 {range_text} 之间",
            "name",
            "range_text",
            "min_value",
            "max_value",
            "unit"),
    SYSTEM_PARAM_SCALE_EXCEEDED(25002, UNPROCESSABLE_CONTENT, "最多 2 位小数"),
    SYSTEM_PARAM_UNCHANGED(25003, UNPROCESSABLE_CONTENT, "与当前值相同"),
    SYSTEM_PARAM_NOT_EDITABLE(25004, UNPROCESSABLE_CONTENT, "该参数由技术人员按环境配置，不能在后台修改"),
    SYSTEM_PARAM_NOT_POSITIVE_INTEGER(25005, UNPROCESSABLE_CONTENT, "请输入正整数"),
    SYSTEM_PARAM_NOT_FOUND(25404, HttpStatus.NOT_FOUND, "参数不存在"),
    SYSTEM_PARAM_CHANGED(25409, CONFLICT, "参数已被修改，请刷新后重试", "current_value"),

    // ---- 26xxx file（api/system.md 2.2）----
    FILE_FORMAT_UNSUPPORTED(
            26001, UNPROCESSABLE_CONTENT, "仅支持 {formats} 格式的{kind_name}", "allowed", "formats", "kind_name"),
    FILE_SIZE_EXCEEDED(
            26002, UNPROCESSABLE_CONTENT, "{kind_name}超过 {max_size}，请重新选择", "max_size", "max_mb", "kind_name"),
    FILE_IMAGE_TOO_SMALL(26003, UNPROCESSABLE_CONTENT, "图片短边需不小于 {min_px} 像素", "min_px", "width", "height"),
    FILE_IMAGE_NOT_SQUARE(26004, UNPROCESSABLE_CONTENT, "图片需为正方形，且边长不小于 {min_px} 像素", "min_px", "width", "height"),
    FILE_VIDEO_TOO_LONG(26005, UNPROCESSABLE_CONTENT, "视频时长不能超过 {max_minutes} 分钟", "max_minutes", "duration_sec"),
    FILE_PURPOSE_UNSUPPORTED(26006, UNPROCESSABLE_CONTENT, "不支持的上传用途"),
    FILE_REFERENCE_INVALID(26007, UNPROCESSABLE_CONTENT, "文件无效或已过期，请重新上传", "file_id"),
    FILE_CORRUPTED(26008, UNPROCESSABLE_CONTENT, "文件已损坏或无法识别，请重新选择"),
    FILE_IMAGE_TOO_LARGE(
            26009,
            UNPROCESSABLE_CONTENT,
            "图片尺寸过大，请将长边缩小到 {suggested_side_px} 像素以内后重新上传",
            "suggested_side_px",
            "width",
            "height"),
    FILE_NOT_FOUND(26404, HttpStatus.NOT_FOUND, "文件不存在"),
    FILE_UPLOAD_FAILED(26501, HttpStatus.SERVICE_UNAVAILABLE, "上传失败，请重试");

    private final int code;
    private final HttpStatus httpStatus;
    private final String messageTemplate;
    private final Set<String> dataKeys;
    private final Set<String> placeholders;

    ErrorCode(int code, HttpStatus httpStatus, String messageTemplate, String... dataKeys) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.messageTemplate = messageTemplate;
        this.dataKeys = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(dataKeys)));
        this.placeholders = MessageTemplate.placeholders(messageTemplate);
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessageTemplate() {
        return messageTemplate;
    }

    /** 失败响应 data 允许出现的键（api.md 2.5），不可变、按声明顺序；没有 data 的码为空集。 */
    public Set<String> getDataKeys() {
        return dataKeys;
    }

    /** 文案中的占位符名，按出现顺序；都必须在 {@link #getDataKeys()} 中。 */
    public Set<String> getPlaceholders() {
        return placeholders;
    }
}

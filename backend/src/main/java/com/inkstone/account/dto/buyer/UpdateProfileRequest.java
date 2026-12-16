package com.inkstone.account.dto.buyer;

import com.inkstone.common.text.CodePointLength;
import jakarta.validation.constraints.NotNull;

/** API-008 请求：昵称去首尾空白后 2–16 个字（码点）。 */
public record UpdateProfileRequest(
        @NotNull @CodePointLength(min = 2, max = 16, message = "昵称需 2–16 个字")
        String nickname) {}

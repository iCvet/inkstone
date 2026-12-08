package com.inkstone.common.text;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** {@link CodePointLength} 的校验器：去首尾空白后按码点计数。 */
public class CodePointLengthValidator implements ConstraintValidator<CodePointLength, CharSequence> {

    private int min;
    private int max;

    @Override
    public void initialize(CodePointLength annotation) {
        if (annotation.min() < 0 || annotation.max() < annotation.min()) {
            throw new IllegalArgumentException(
                    "invalid @CodePointLength range: " + annotation.min() + ".." + annotation.max());
        }
        this.min = annotation.min();
        this.max = annotation.max();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int length = CodePoints.strippedLength(value.toString());
        return length >= min && length <= max;
    }
}

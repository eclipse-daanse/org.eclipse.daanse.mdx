/*
* Copyright (c) 2026 Contributors to the Eclipse Foundation.
*
* This program and the accompanying materials are made
* available under the terms of the Eclipse Public License 2.0
* which is available at https://www.eclipse.org/legal/epl-2.0/
*
* SPDX-License-Identifier: EPL-2.0
*
* Contributors:
*   SmartCity Jena - initial
*   Stefan Bischof (bipolis.org) - initial
*/
package org.eclipse.daanse.mdx.parser.cccx;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.daanse.mdx.model.api.expression.CallExpression;
import org.eclipse.daanse.mdx.model.api.expression.MdxExpression;
import org.eclipse.daanse.mdx.model.api.expression.NumericLiteral;
import org.eclipse.daanse.mdx.model.api.expression.StringLiteral;
import org.eclipse.daanse.mdx.model.api.expression.SymbolLiteral;
import org.eclipse.daanse.mdx.parser.api.MdxParserException;
import org.junit.jupiter.api.Test;

/**
 * The shapes of the trees the cccx parser builds where they are easy to get wrong. CCCMdxParserTest holds the
 * other ccc parser to the same assertions, so the two build the same trees. The trees are compared through the model
 * api, as the two parsers build them from different classes.
 */
class CCCXMdxParserTest {

    /** The tree written out: a call as kind and name of its operation with its operands in parentheses. */
    private static String tree(String mdx) throws MdxParserException {
        return write(new MdxParserWrapper(mdx, Set.of()).parseExpression());
    }

    private static String write(MdxExpression expression) {
        return switch (expression) {
        case CallExpression call -> call.operationAtom().getClass().getSimpleName().replace("OperationAtom", "") + " "
                + call.operationAtom().name() + "("
                + call.expressions().stream().map(CCCXMdxParserTest::write).collect(Collectors.joining(", ")) + ")";
        case NumericLiteral number -> number.value().toPlainString();
        case StringLiteral string -> "'" + string.value() + "'";
        case SymbolLiteral symbol -> "Symbol " + symbol.value();
        default -> throw new AssertionError("not expected here: " + expression);
        };
    }

    @Test
    void notInIsNotAroundIn() throws MdxParserException {
        assertThat(tree("1 NOT IN 2")).isEqualTo("Prefix NOT(Infix IN(1, 2))");
    }

    @Test
    void notMatchesIsNotAroundMatches() throws MdxParserException {
        assertThat(tree("'a' NOT MATCHES 'b'")).isEqualTo("Prefix NOT(Infix MATCHES('a', 'b'))");
    }

    @Test
    void theTypeOfACastIsASymbol() throws MdxParserException {
        assertThat(tree("Cast(1 AS Integer)")).isEqualTo("Cast Cast(1, Symbol Integer)");
    }

    @Test
    void aLeadingPlusLeavesTheOperandAlone() throws MdxParserException {
        assertThat(tree("+1")).isEqualTo("1");
        assertThat(tree("+ 1 - 2")).isEqualTo("Infix -(1, 2)");
    }

    @Test
    void aBlockCommentEndsAtTheFirstClose() throws MdxParserException {
        // were comments nested, the comment would still be open and the expression would be the 1 alone
        assertThat(tree("1 /* a /* b */ + 2")).isEqualTo("Infix +(1, 2)");
    }

    @Test
    void aLineCommentEndsAtCarriageReturnAndAtTheEnd() throws MdxParserException {
        assertThat(tree("1 -- a\r+ 2")).isEqualTo("Infix +(1, 2)");
        assertThat(tree("1 -- a\n+ 2")).isEqualTo("Infix +(1, 2)");
        assertThat(tree("1 -- a")).isEqualTo("1");
    }
}

package cb.psi.parse;

import cb.psi.CbToken;
import com.intellij.lang.PsiBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Port of carbon-lang/toolchain/parse/parse.cpp: the main loop which runs handlers until the state
 * stack is empty.
 */
public final class Parse {

  private Parse() {
  }

  /** Parses the whole file. The caller owns the root marker. */
  public static void parse(@NotNull PsiBuilder builder) {
    Context context = new Context(builder);

    while (true) {
      context.pushState(StateKind.DeclScopeLoopAsRegular);
      runStateLoop(context);

      if (context.atEnd()) {
        break;
      }

      // IDE-specific: the file-level declaration loop ends at a `}`, like any declaration scope.
      // Carbon's lexer never produces an unmatched `}`: it repairs mismatched brackets before parsing,
      // either replacing a stray `}` with an Error token or inserting a recovery `{` to pair with it
      // (lex.cpp, DiagnoseAndFixMismatchedBrackets). So Carbon's loop always ends at FileEnd, and an
      // Error token is reported by HandleDecl as an unrecognized declaration. Our lexer can't repair
      // brackets, so here the `}` is reported and skipped, and the file-level loop starts again.
      assert context.positionIs(CbToken.CloseCurlyBrace);
      PsiBuilder.Marker error = builder.mark();
      context.consume();
      error.error("Unmatched '}'");
    }
  }

  private static void runStateLoop(@NotNull Context context) {
    while (!context.isStateStackEmpty()) {
      switch (context.topState().kind()) {
        case DeclAsClass -> HandleDeclScopeLoop.handleDeclAsClass(context);
        case DeclAsInterface -> HandleDeclScopeLoop.handleDeclAsInterface(context);
        case DeclAsRegular -> HandleDeclScopeLoop.handleDeclAsRegular(context);
        case DeclScopeLoopAsClass -> HandleDeclScopeLoop.handleDeclScopeLoopAsClass(context);
        case DeclScopeLoopAsInterface -> HandleDeclScopeLoop.handleDeclScopeLoopAsInterface(context);
        case DeclScopeLoopAsRegular -> HandleDeclScopeLoop.handleDeclScopeLoopAsRegular(context);
        case TypeAfterIntroducerAsClass -> HandleType.handleTypeAfterIntroducerAsClass(context);
        case TypeAfterIntroducerAsInterface -> HandleType.handleTypeAfterIntroducerAsInterface(context);
        case TypeAfterIntroducerAsNamedConstraint -> HandleType.handleTypeAfterIntroducerAsNamedConstraint(context);
        case DeclOrDefinitionAsClass -> HandleDeclDefinition.handleDeclOrDefinitionAsClass(context);
        case DeclOrDefinitionAsInterface -> HandleDeclDefinition.handleDeclOrDefinitionAsInterface(context);
        case DeclOrDefinitionAsNamedConstraint -> HandleDeclDefinition.handleDeclOrDefinitionAsNamedConstraint(context);
        case DeclDefinitionFinishAsClass -> HandleDeclDefinition.handleDeclDefinitionFinishAsClass(context);
        case DeclDefinitionFinishAsInterface -> HandleDeclDefinition.handleDeclDefinitionFinishAsInterface(context);
        case DeclDefinitionFinishAsNamedConstraint -> HandleDeclDefinition.handleDeclDefinitionFinishAsNamedConstraint(context);
        case ExportName -> HandleImportAndPackage.handleExportName(context);
        case ExportNameFinish -> HandleImportAndPackage.handleExportNameFinish(context);
        case Import -> HandleImportAndPackage.handleImport(context);
        case Library -> HandleImportAndPackage.handleLibrary(context);
        case Package -> HandleImportAndPackage.handlePackage(context);
        case Alias -> HandleAlias.handleAlias(context);
        case AliasAfterName -> HandleAlias.handleAliasAfterName(context);
        case AliasFinish -> HandleAlias.handleAliasFinish(context);
        case Expr -> HandleExpr.handleExpr(context);
        case ExprInPostfix -> HandleExpr.handleExprInPostfix(context);
        case ExprInPostfixLoop -> HandleExpr.handleExprInPostfixLoop(context);
        case ExprLoop -> HandleExpr.handleExprLoop(context);
        case ExprLoopForInfixOperator -> HandleExpr.handleExprLoopForInfixOperator(context);
        case ExprLoopForPrefixOperator -> HandleExpr.handleExprLoopForPrefixOperator(context);
        case ExprLoopForShortCircuitOperatorAsAnd -> HandleExpr.handleExprLoopForShortCircuitOperatorAsAnd(context);
        case ExprLoopForShortCircuitOperatorAsOr -> HandleExpr.handleExprLoopForShortCircuitOperatorAsOr(context);
        case PeriodAsExpr -> HandlePeriod.handlePeriodAsExpr(context);
        case PeriodAsStruct -> HandlePeriod.handlePeriodAsStruct(context);
        case BraceExpr -> HandleBraceExpr.handleBraceExpr(context);
        case BraceExprParamAsType -> HandleBraceExpr.handleBraceExprParamAsType(context);
        case BraceExprParamAsValue -> HandleBraceExpr.handleBraceExprParamAsValue(context);
        case BraceExprParamAsUnknown -> HandleBraceExpr.handleBraceExprParamAsUnknown(context);
        case BraceExprParamAfterDesignatorAsType -> HandleBraceExpr.handleBraceExprParamAfterDesignatorAsType(context);
        case BraceExprParamAfterDesignatorAsValue -> HandleBraceExpr.handleBraceExprParamAfterDesignatorAsValue(context);
        case BraceExprParamAfterDesignatorAsUnknown -> HandleBraceExpr.handleBraceExprParamAfterDesignatorAsUnknown(context);
        case BraceExprParamFinishAsType -> HandleBraceExpr.handleBraceExprParamFinishAsType(context);
        case BraceExprParamFinishAsValue -> HandleBraceExpr.handleBraceExprParamFinishAsValue(context);
        case BraceExprParamFinishAsUnknown -> HandleBraceExpr.handleBraceExprParamFinishAsUnknown(context);
        case BraceExprFinishAsType -> HandleBraceExpr.handleBraceExprFinishAsType(context);
        case BraceExprFinishAsValue -> HandleBraceExpr.handleBraceExprFinishAsValue(context);
        case BraceExprFinishAsUnknown -> HandleBraceExpr.handleBraceExprFinishAsUnknown(context);
        case ArrowExpr -> HandlePeriod.handleArrowExpr(context);
        case CompoundMemberAccess -> HandlePeriod.handleCompoundMemberAccess(context);
        case CompoundPointerMemberAccess -> HandlePeriod.handleCompoundPointerMemberAccess(context);
        case OnlyParenExpr -> HandleParenExpr.handleOnlyParenExpr(context);
        case OnlyParenExprFinish -> HandleParenExpr.handleOnlyParenExprFinish(context);
        case ParenExpr -> HandleParenExpr.handleParenExpr(context);
        case ExprAfterOpenParenFinish -> HandleParenExpr.handleExprAfterOpenParenFinish(context);
        case TupleLiteralElementFinish -> HandleParenExpr.handleTupleLiteralElementFinish(context);
        case ParenExprFinish -> HandleParenExpr.handleParenExprFinish(context);
        case TupleLiteralFinish -> HandleParenExpr.handleTupleLiteralFinish(context);
        case CallExpr -> HandleParenExpr.handleCallExpr(context);
        case CallExprFinish -> HandleParenExpr.handleCallExprFinish(context);
        case IndexExpr -> HandleIndexExpr.handleIndexExpr(context);
        case IndexExprFinish -> HandleIndexExpr.handleIndexExprFinish(context);
        case DeclNameAndParams -> HandleDeclNameAndParams.handleDeclNameAndParams(context);
        case DeclNameAndParamsAfterImplicit -> HandleDeclNameAndParams.handleDeclNameAndParamsAfterImplicit(context);
        case DeclNameAndParamsAfterParams -> HandleDeclNameAndParams.handleDeclNameAndParamsAfterParams(context);
        case Namespace -> HandleNamespace.handleNamespace(context);
        case NamespaceFinish -> HandleNamespace.handleNamespaceFinish(context);
        case PatternListAsImplicit, PatternListAsExplicit -> Unported.handleUnportedPatternList(context);
        case UnportedDecl -> Unported.handleUnportedDecl(context);
      }
    }
  }
}

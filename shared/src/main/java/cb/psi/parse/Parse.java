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
        case Let -> HandleLet.handleLet(context);
        case LetAfterPatternAsRegular -> HandleLet.handleLetAfterPatternAsRegular(context);
        case LetAfterPatternAsAssociatedConstant -> HandleLet.handleLetAfterPatternAsAssociatedConstant(context);
        case LetFinishAsRegular -> HandleLet.handleLetFinishAsRegular(context);
        case LetFinishAsAssociatedConstant -> HandleLet.handleLetFinishAsAssociatedConstant(context);
        case AssociatedConstant -> HandleLet.handleAssociatedConstant(context);
        case VarAsRegular -> HandleVar.handleVarAsRegular(context);
        case VarAfterPattern -> HandleVar.handleVarAfterPattern(context);
        case VarFinish -> HandleVar.handleVarFinish(context);
        case VariablePattern -> HandleVar.handleVariablePattern(context);
        case FinishVariablePattern -> HandleVar.handleFinishVariablePattern(context);
        case Pattern -> HandlePattern.handlePattern(context);
        case ExprPattern -> HandlePattern.handleExprPattern(context);
        case BindingPattern -> HandleBindingPattern.handleBindingPattern(context);
        case BindingPatternFinishAsGeneric -> HandleBindingPattern.handleBindingPatternFinishAsGeneric(context);
        case BindingPatternFinishAsRegular -> HandleBindingPattern.handleBindingPatternFinishAsRegular(context);
        case BindingPatternFinishAsForm -> HandleBindingPattern.handleBindingPatternFinishAsForm(context);
        case UnusedPattern -> HandleUnused.handleUnusedPattern(context);
        case FinishUnusedPattern -> HandleUnused.handleFinishUnusedPattern(context);
        case PatternListAsTuple -> HandlePatternList.handlePatternListAsTuple(context);
        case PatternListAsStruct -> HandlePatternList.handlePatternListAsStruct(context);
        case PatternListAsExplicit -> HandlePatternList.handlePatternListAsExplicit(context);
        case PatternListAsImplicit -> HandlePatternList.handlePatternListAsImplicit(context);
        case PatternListElementAsTuple -> HandlePatternList.handlePatternListElementAsTuple(context);
        case PatternListElementAsStruct -> HandlePatternList.handlePatternListElementAsStruct(context);
        case PatternListElementAsExplicit -> HandlePatternList.handlePatternListElementAsExplicit(context);
        case PatternListElementAsImplicit -> HandlePatternList.handlePatternListElementAsImplicit(context);
        case PatternListElementCheckForDefaultValue -> HandlePatternList.handlePatternListElementCheckForDefaultValue(context);
        case PatternListElementFinishDefaultValue -> HandlePatternList.handlePatternListElementFinishDefaultValue(context);
        case PatternListElementFinishAsTuple -> HandlePatternList.handlePatternListElementFinishAsTuple(context);
        case PatternListElementFinishAsStruct -> HandlePatternList.handlePatternListElementFinishAsStruct(context);
        case PatternListElementFinishAsExplicit -> HandlePatternList.handlePatternListElementFinishAsExplicit(context);
        case PatternListElementFinishAsImplicit -> HandlePatternList.handlePatternListElementFinishAsImplicit(context);
        case PatternListFinishAsParen -> HandlePatternList.handlePatternListFinishAsParen(context);
        case PatternListFinishAsTuple -> HandlePatternList.handlePatternListFinishAsTuple(context);
        case PatternListFinishAsStruct -> HandlePatternList.handlePatternListFinishAsStruct(context);
        case StructPatternDesignatedFieldFinish -> HandlePatternList.handleStructPatternDesignatedFieldFinish(context);
        case StructPatternFieldAfterDesignator -> HandlePatternList.handleStructPatternFieldAfterDesignator(context);
        case StructPatternUnderscore -> HandlePatternList.handleStructPatternUnderscore(context);
        case PatternListFinishAsExplicit -> HandlePatternList.handlePatternListFinishAsExplicit(context);
        case PatternListFinishAsImplicit -> HandlePatternList.handlePatternListFinishAsImplicit(context);
        case IfExprFinishCondition -> HandleIfExpr.handleIfExprFinishCondition(context);
        case IfExprFinishThen -> HandleIfExpr.handleIfExprFinishThen(context);
        case IfExprFinishElse -> HandleIfExpr.handleIfExprFinishElse(context);
        case IfExprFinish -> HandleIfExpr.handleIfExprFinish(context);
        case RequirementBegin -> HandleRequirement.handleRequirementBegin(context);
        case RequirementOperator -> HandleRequirement.handleRequirementOperator(context);
        case RequirementOperatorFinish -> HandleRequirement.handleRequirementOperatorFinish(context);
        case WhereFinish -> HandleRequirement.handleWhereFinish(context);
        case WhereAssignment -> HandleWhere.handleWhereAssignment(context);
        case WhereAssignmentDecl -> HandleWhere.handleWhereAssignmentDecl(context);
        case ImplAfterIntroducer -> HandleImpl.handleImplAfterIntroducer(context);
        case ImplAfterForall -> HandleImpl.handleImplAfterForall(context);
        case ImplBeforeAs -> HandleImpl.handleImplBeforeAs(context);
        case DeclOrDefinitionAsImpl -> HandleDeclDefinition.handleDeclOrDefinitionAsImpl(context);
        case DeclDefinitionFinishAsImpl -> HandleDeclDefinition.handleDeclDefinitionFinishAsImpl(context);
        case FunctionIntroducer -> HandleFunction.handleFunctionIntroducer(context);
        case FunctionAfterParams -> HandleFunction.handleFunctionAfterParams(context);
        case ReturnTypeOrFormExpr -> HandleFunction.handleReturnTypeOrFormExpr(context);
        case PrimitiveFormFinish -> HandleFormLiteral.handlePrimitiveFormFinish(context);
        case ArrayExpr -> HandleArrayExpr.handleArrayExpr(context);
        case ArrayExprComma -> HandleArrayExpr.handleArrayExprComma(context);
        case ArrayExprFinish -> HandleArrayExpr.handleArrayExprFinish(context);
        case TypeOfExpr -> HandleTypeofExpr.handleTypeOfExpr(context);
        case TypeOfExprFinish -> HandleTypeofExpr.handleTypeOfExprFinish(context);
        case FormLiteral -> HandleFormLiteral.handleFormLiteral(context);
        case PrimitiveForm -> HandleFormLiteral.handlePrimitiveForm(context);
        case FormLiteralFinish -> HandleFormLiteral.handleFormLiteralFinish(context);
        case LambdaIntroducer -> HandleLambda.handleLambdaIntroducer(context);
        case LambdaAfterIntroducer -> HandleLambda.handleLambdaAfterIntroducer(context);
        case LambdaAfterImplicitParams -> HandleLambda.handleLambdaAfterImplicitParams(context);
        case LambdaAfterParams -> HandleLambda.handleLambdaAfterParams(context);
        case LambdaBody -> HandleLambda.handleLambdaBody(context);
        case LambdaBodyFinish -> HandleLambda.handleLambdaBodyFinish(context);
        case LambdaTerseBodyFinish -> HandleLambda.handleLambdaTerseBodyFinish(context);
        case FunctionReturnTypeFinish -> HandleFunction.handleFunctionReturnTypeFinish(context);
        case FunctionReturnFormFinish -> HandleFunction.handleFunctionReturnFormFinish(context);
        case FunctionSignatureFinish -> HandleFunction.handleFunctionSignatureFinish(context);
        case FunctionDefinitionFinish -> HandleFunction.handleFunctionDefinitionFinish(context);
        case FunctionTerseBodyFinish -> HandleFunction.handleFunctionTerseBodyFinish(context);
        case StatementScopeLoop -> HandleStatement.handleStatementScopeLoop(context);
        case Statement -> HandleStatement.handleStatement(context);
        case StatementBreakFinish -> HandleStatement.handleStatementBreakFinish(context);
        case StatementContinueFinish -> HandleStatement.handleStatementContinueFinish(context);
        case StatementForHeader -> HandleStatement.handleStatementForHeader(context);
        case StatementForHeaderIn -> HandleStatement.handleStatementForHeaderIn(context);
        case StatementForHeaderFinish -> HandleStatement.handleStatementForHeaderFinish(context);
        case StatementForFinish -> HandleStatement.handleStatementForFinish(context);
        case StatementIf -> HandleStatement.handleStatementIf(context);
        case StatementIfConditionFinish -> HandleStatement.handleStatementIfConditionFinish(context);
        case StatementIfThenBlockFinish -> HandleStatement.handleStatementIfThenBlockFinish(context);
        case StatementIfElseBlockFinish -> HandleStatement.handleStatementIfElseBlockFinish(context);
        case StatementReturn -> HandleStatement.handleStatementReturn(context);
        case StatementReturnFinish -> HandleStatement.handleStatementReturnFinish(context);
        case StatementPackExpansionFinish -> HandleStatement.handleStatementPackExpansionFinish(context);
        case StatementWhile -> HandleStatement.handleStatementWhile(context);
        case StatementWhileConditionFinish -> HandleStatement.handleStatementWhileConditionFinish(context);
        case StatementWhileBlockFinish -> HandleStatement.handleStatementWhileBlockFinish(context);
        case CodeBlock -> HandleCodeBlock.handleCodeBlock(context);
        case CodeBlockFinish -> HandleCodeBlock.handleCodeBlockFinish(context);
        case ParenConditionAsIf -> HandleParenCondition.handleParenConditionAsIf(context);
        case ParenConditionAsWhile -> HandleParenCondition.handleParenConditionAsWhile(context);
        case ParenConditionFinishAsIf -> HandleParenCondition.handleParenConditionFinishAsIf(context);
        case ParenConditionFinishAsWhile -> HandleParenCondition.handleParenConditionFinishAsWhile(context);
        case ParenConditionAsMatch -> HandleParenCondition.handleParenConditionAsMatch(context);
        case ParenConditionFinishAsMatch -> HandleParenCondition.handleParenConditionFinishAsMatch(context);
        case ExprStatementFinish -> HandleExpr.handleExprStatementFinish(context);
        case VarAsReturned -> HandleVar.handleVarAsReturned(context);
        case MatchIntroducer -> HandleMatch.handleMatchIntroducer(context);
        case MatchConditionFinish -> HandleMatch.handleMatchConditionFinish(context);
        case MatchCaseLoop -> HandleMatch.handleMatchCaseLoop(context);
        case MatchCaseLoopAfterDefault -> HandleMatch.handleMatchCaseLoopAfterDefault(context);
        case MatchCaseIntroducer -> HandleMatch.handleMatchCaseIntroducer(context);
        case MatchCaseAfterPattern -> HandleMatch.handleMatchCaseAfterPattern(context);
        case MatchCaseGuardFinish -> HandleMatch.handleMatchCaseGuardFinish(context);
        case MatchCaseStart -> HandleMatch.handleMatchCaseStart(context);
        case MatchDefaultIntroducer -> HandleMatch.handleMatchDefaultIntroducer(context);
        case MatchHandlerFinish -> HandleMatch.handleMatchHandlerFinish(context);
        case MatchStatementFinish -> HandleMatch.handleMatchStatementFinish(context);
        case AdaptAfterIntroducer -> HandleAdapt.handleAdaptAfterIntroducer(context);
        case AdaptDecl -> HandleAdapt.handleAdaptDecl(context);
        case BaseAfterIntroducer -> HandleBase.handleBaseAfterIntroducer(context);
        case BaseDecl -> HandleBase.handleBaseDecl(context);
        case ChoiceIntroducer -> HandleChoice.handleChoiceIntroducer(context);
        case ChoiceDefinitionStart -> HandleChoice.handleChoiceDefinitionStart(context);
        case ChoiceAlternative -> HandleChoice.handleChoiceAlternative(context);
        case ChoiceAlternativeFinish -> HandleChoice.handleChoiceAlternativeFinish(context);
        case ChoiceDefinitionFinish -> HandleChoice.handleChoiceDefinitionFinish(context);
        case FriendDecl -> HandleFriend.handleFriendDecl(context);
        case InlineDeclAfterIntroducer -> HandleInlineDecl.handleInlineDeclAfterIntroducer(context);
        case MatchFirst -> HandleMatchFirst.handleMatchFirst(context);
        case MatchFirstFinish -> HandleMatchFirst.handleMatchFirstFinish(context);
        case ObserveAfterIntroducer -> HandleObserve.handleObserveAfterIntroducer(context);
        case ObserveOperator -> HandleObserve.handleObserveOperator(context);
        case ObserveFinishOperator -> HandleObserve.handleObserveFinishOperator(context);
        case ObserveDecl -> HandleObserve.handleObserveDecl(context);
        case RequireAfterIntroducer -> HandleRequire.handleRequireAfterIntroducer(context);
        case RequireBeforeImpls -> HandleRequire.handleRequireBeforeImpls(context);
        case RequireDecl -> HandleRequire.handleRequireDecl(context);
      }
    }
  }
}

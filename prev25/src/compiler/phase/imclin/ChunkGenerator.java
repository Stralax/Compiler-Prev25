package compiler.phase.imclin;

import java.util.*;
import compiler.phase.abstr.*;
import compiler.phase.memory.*;
import compiler.phase.seman.*;
import compiler.phase.imcgen.*;
import java.util.*;

/**TO DO COMMENT */
public class ChunkGenerator implements AST.FullVisitor<Object, Object> {

    /**TO DO COMMENT*/
    public ChunkGenerator(){}

    /**TO DO COMMENT
    * @param stmts stmts
    * @return IMC.Stmt
    */
    Vector<IMC.Stmt> linearize(Vector<IMC.Stmt> stmts) {
        Vector<IMC.Stmt> linearized = new Vector<>();
        
        for (IMC.Stmt stmt : stmts) {
            if (stmt instanceof IMC.MOVE) {
                IMC.MOVE move = (IMC.MOVE)stmt;
                Vector<IMC.Stmt> srcStmts = new Vector<>();
                IMC.Expr src = linearizeExpr(move.src, srcStmts, false);
                
                // Special handling for different destination types
                /*if (move.dst instanceof IMC.TEMP) {
                    IMC.TEMP dstTemp = (IMC.TEMP)move.dst;
                    
                    MEM.Temp newTemp = new MEM.Temp();
                    // Dodamo inicializacijo novega temp s staro vrednostjo
                    linearized.add(new IMC.MOVE(new IMC.TEMP(newTemp), dstTemp));
                    //MEM.Temp replacementTemp = tempReplacements.get(dstTemp.temp);
                    linearized.addAll(srcStmts);
                    // Shranimo v nadomestni temp
                    linearized.add(new IMC.MOVE(new IMC.TEMP(newTemp), src));
                }
                else*/ if (move.dst instanceof IMC.MEM8 || move.dst instanceof IMC.MEM1) {
                    IMC.Expr memDst = (IMC.Expr)move.dst;
                    Vector<IMC.Stmt> addrStmts = new Vector<>();
                    IMC.Expr addr = linearizeExpr(
                        memDst instanceof IMC.MEM8 ? ((IMC.MEM8)memDst).addr : ((IMC.MEM1)memDst).addr, 
                        addrStmts, 
                        true
                    );
                    
                    linearized.addAll(addrStmts);
                    linearized.addAll(srcStmts);
                    if (memDst instanceof IMC.MEM8) {
                        linearized.add(new IMC.MOVE(new IMC.MEM8(addr), src));
                    } else {
                        linearized.add(new IMC.MOVE(new IMC.MEM1(addr), src));
                    }
                } 
                else {
                    linearized.addAll(srcStmts);
                    linearized.add(new IMC.MOVE(move.dst, src));
                }
            }
            else if (stmt instanceof IMC.JUMP) {
                IMC.JUMP jump = (IMC.JUMP)stmt;
                Vector<IMC.Stmt> addrStmts = new Vector<>();
                IMC.Expr addr = linearizeExpr(jump.addr, addrStmts, false);
                linearized.addAll(addrStmts);
                linearized.add(new IMC.JUMP(addr));
            }
            else if (stmt instanceof IMC.CJUMP) {
                IMC.CJUMP cjump = (IMC.CJUMP)stmt;
                Vector<IMC.Stmt> condStmts = new Vector<>();
                IMC.Expr cond = linearizeExpr(cjump.cond, condStmts, false);
                linearized.addAll(condStmts);
                MEM.Label meMlab = new MEM.Label();
                linearized.add(new IMC.CJUMP(cond, cjump.posAddr, new IMC.NAME(meMlab)));
                linearized.add(new IMC.LABEL(meMlab));
                linearized.add(new IMC.JUMP(cjump.negAddr));
            }
            else if (stmt instanceof IMC.STMTS) {
                linearized.addAll(linearize(((IMC.STMTS)stmt).stmts));
            }
            else if (stmt instanceof IMC.LABEL) {
                linearized.add(stmt);
            }
            else if (stmt instanceof IMC.ESTMT) {
                IMC.ESTMT estmt = (IMC.ESTMT)stmt;
                Vector<IMC.Stmt> exprStmts = new Vector<>();
                linearizeExpr(estmt.expr, exprStmts, false);
                linearized.addAll(exprStmts);
            }
            else {
                throw new RuntimeException("Unhandled statement type: " + stmt.getClass());
            }
        }
        
        return linearized;
    }

    /**TO DO COMMENT
    * @param expr expr 
    * @param stmts stmts
    * @param isDestination isDestination
    * @return IMC.Expr
    */
    IMC.Expr linearizeExpr(IMC.Expr expr, Vector<IMC.Stmt> stmts, boolean isDestination) {
        if (expr instanceof IMC.BINOP) {
            IMC.BINOP binop = (IMC.BINOP)expr;
            IMC.Expr left = linearizeExpr(binop.fstExpr, stmts, false);
            IMC.Expr right = linearizeExpr(binop.sndExpr, stmts, false);
            IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
            stmts.add(new IMC.MOVE(tempExpr, new IMC.BINOP(binop.oper, left, right)));
            return tempExpr;
        } 
        else if (expr instanceof IMC.UNOP) {
            IMC.UNOP unop = (IMC.UNOP)expr;
            IMC.Expr subExpr = linearizeExpr(unop.subExpr, stmts, false);
            IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
            stmts.add(new IMC.MOVE(tempExpr, new IMC.UNOP(unop.oper, subExpr)));
            return tempExpr;
        }
        else if (expr instanceof IMC.MEM8) {
            IMC.MEM8 mem = (IMC.MEM8)expr;
            IMC.Expr addr = linearizeExpr(mem.addr, stmts, true);
            if (false) {
                return addr;
            } else {
                IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
                stmts.add(new IMC.MOVE(tempExpr, new IMC.MEM8(addr)));
                return tempExpr;
            }
        }
        else if (expr instanceof IMC.MEM1) {
            IMC.MEM1 mem = (IMC.MEM1)expr;
            IMC.Expr addr = linearizeExpr(mem.addr, stmts, true);
            if (false) {
                return addr;
            } else {
                IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
                stmts.add(new IMC.MOVE(tempExpr, new IMC.MEM1(addr)));
                return tempExpr;
            }
        }
        else if (expr instanceof IMC.CALL) {
            IMC.CALL call = (IMC.CALL)expr;
            IMC.Expr addr = linearizeExpr(call.addr, stmts, false);
            Vector<IMC.Expr> linearizedArgs = new Vector<>();
            for (IMC.Expr arg : call.args) {
                linearizedArgs.add(linearizeExpr(arg, stmts, false));
            }
            IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
            stmts.add(new IMC.MOVE(tempExpr, new IMC.CALL(addr, call.offs, linearizedArgs)));
            return tempExpr;
        }
        else if (expr instanceof IMC.SEXPR) {
            IMC.SEXPR sexpr = (IMC.SEXPR)expr;
            Vector<IMC.Stmt> stmtPart = linearize(new Vector<>(List.of(sexpr.stmt)));
            stmts.addAll(stmtPart);
            return linearizeExpr(sexpr.expr, stmts, isDestination);
        }
        else if (expr instanceof IMC.TEMP) {
            //if (!isDestination) {
                // IMC.TEMP tempExpr = new IMC.TEMP(new MEM.Temp());
                // stmts.add(new IMC.MOVE(tempExpr, expr));
                // return tempExpr;
            //}
            return expr;
        }
        // Simple expressions that don't need linearization
        else if (expr instanceof IMC.CONST || expr instanceof IMC.NAME) {
            return expr;
        }
        
        throw new RuntimeException("Unhandled expression type: " + expr.getClass());
    }
    // ----- Trees -----

    @Override
    public Object visit(AST.Nodes<? extends AST.Node> nodes, Object object) {
        for (final AST.Node node : nodes)
            if ((node != null) || (!compiler.Compiler.devMode()))
                node.accept(this, object);
        return null;
    }

    // ----- Definitions -----

    @Override
    public Object visit(AST.TypDefn typDefn, Object object) {
        if ((typDefn.type != null) || (!compiler.Compiler.devMode()))
            typDefn.type.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.VarDefn varDefn, Object object) {
        varDefn.type.accept(this, object);
        

        MEM.Access memAc = Memory.accesses.get(varDefn);
        if(memAc instanceof MEM.AbsAccess){
            MEM.AbsAccess ab = (MEM.AbsAccess ) memAc;
            ImcLin.addDataChunk(new LIN.DataChunk(ab));
        }
        return null;
    }

    @Override
    public Object visit(AST.DefFunDefn defFunDefn, Object object) {
        
        MEM.Frame frame = Memory.frames.get(defFunDefn);
        MEM.Label entry = ImcGen.entryLabel.get(defFunDefn);
        MEM.Label exit = ImcGen.exitLabel.get(defFunDefn);
        Vector<IMC.Stmt> stmts = ImcGenerator.line.get(defFunDefn.name);
        Vector<IMC.Stmt> linearization = new Vector<IMC.Stmt>(linearize(stmts)); //new Vector<IMC.Stmt>(); 
        Vector<IMC.Stmt> result =  new Vector<IMC.Stmt>();
        result.add(new IMC.LABEL(entry));
        result.addAll(linearization);

        
        defFunDefn.pars.accept(this, object);
        defFunDefn.type.accept(this, object);
        defFunDefn.stmts.accept(this, object);
        
        result.add(new IMC.LABEL(exit));
        ImcLin.addCodeChunk(new LIN.CodeChunk(frame, result, entry, exit));

        return null;
    }

    @Override
    public Object visit(AST.ExtFunDefn extFunDefn, Object object) {
        if ((extFunDefn.pars != null) || (!compiler.Compiler.devMode()))
            extFunDefn.pars.accept(this, object);
        if ((extFunDefn.type != null) || (!compiler.Compiler.devMode()))
            extFunDefn.type.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.ParDefn parDefn, Object object) {
        if ((parDefn.type != null) || (!compiler.Compiler.devMode()))
            parDefn.type.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.CompDefn compDefn, Object object) {
        if ((compDefn.type != null) || (!compiler.Compiler.devMode()))
            compDefn.type.accept(this, object);
        return null;
    }

    // ----- Statements -----

    @Override
    public Object visit(AST.LetStmt letStmt, Object object) {
        if ((letStmt.defns != null) || (!compiler.Compiler.devMode()))
            letStmt.defns.accept(this, object);
        if ((letStmt.stmts != null) || (!compiler.Compiler.devMode()))
            letStmt.stmts.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.AssignStmt assignStmt, Object object) {
        if ((assignStmt.dstExpr != null) || (!compiler.Compiler.devMode()))
            assignStmt.dstExpr.accept(this, object);
        if ((assignStmt.srcExpr != null) || (!compiler.Compiler.devMode()))
            assignStmt.srcExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.ExprStmt callStmt, Object object) {
        if ((callStmt.expr != null) || (!compiler.Compiler.devMode()))
            callStmt.expr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.IfThenStmt ifThenStmt, Object object) {
        if ((ifThenStmt.condExpr != null) || (!compiler.Compiler.devMode()))
            ifThenStmt.condExpr.accept(this, object);
        if ((ifThenStmt.thenStmt != null) || (!compiler.Compiler.devMode()))
            ifThenStmt.thenStmt.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.IfThenElseStmt ifThenElseStmt, Object object) {
        if ((ifThenElseStmt.condExpr != null) || (!compiler.Compiler.devMode()))
            ifThenElseStmt.condExpr.accept(this, object);
        if ((ifThenElseStmt.thenStmt != null) || (!compiler.Compiler.devMode()))
            ifThenElseStmt.thenStmt.accept(this, object);
        if ((ifThenElseStmt.elseStmt != null) || (!compiler.Compiler.devMode()))
            ifThenElseStmt.elseStmt.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.ReturnStmt returnStmt, Object object) {
        if ((returnStmt.retExpr != null) || (!compiler.Compiler.devMode()))
            returnStmt.retExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.WhileStmt whileStmt, Object object) {
        if ((whileStmt.condExpr != null) || (!compiler.Compiler.devMode()))
            whileStmt.condExpr.accept(this, object);
        if ((whileStmt.stmts != null) || (!compiler.Compiler.devMode()))
            whileStmt.stmts.accept(this, object);
        return null;
    }

    // ----- Types -----

    @Override
    public Object visit(AST.AtomType atomType, Object object) {
        return null;
    }

    @Override
    public Object visit(AST.ArrType arrType, Object object) {
        if ((arrType.elemType != null) || (!compiler.Compiler.devMode()))
            arrType.elemType.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.PtrType ptrType, Object object) {
        if ((ptrType.baseType != null) || (!compiler.Compiler.devMode()))
            ptrType.baseType.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.StrType strType, Object object) {
        if ((strType.comps != null) || (!compiler.Compiler.devMode()))
            strType.comps.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.UniType uniType, Object object) {
        if ((uniType.comps != null) || (!compiler.Compiler.devMode()))
            uniType.comps.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.FunType funType, Object object) {
        if ((funType.parTypes != null) || (!compiler.Compiler.devMode()))
            funType.parTypes.accept(this, object);
        if ((funType.resType != null) || (!compiler.Compiler.devMode()))
            funType.resType.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.NameType nameType, Object object) {
        return null;
    }

    // ----- Expressions -----

    @Override
    public Object visit(AST.ArrExpr arrExpr, Object object) {
        if ((arrExpr.arrExpr != null) || (!compiler.Compiler.devMode()))
            arrExpr.arrExpr.accept(this, object);
        if ((arrExpr.idx != null) || (!compiler.Compiler.devMode()))
            arrExpr.idx.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.AtomExpr atomExpr, Object object) {
        if (atomExpr.type == AST.AtomExpr.Type.STR) {
            MEM.AbsAccess ab = Memory.strings.get(atomExpr);
            ImcLin.addDataChunk(new LIN.DataChunk(ab));
        }
        return null;
    }

    @Override
    public Object visit(AST.BinExpr binExpr, Object object) {
        if ((binExpr.fstExpr != null) || (!compiler.Compiler.devMode()))
            binExpr.fstExpr.accept(this, object);
        if ((binExpr.sndExpr != null) || (!compiler.Compiler.devMode()))
            binExpr.sndExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.CallExpr callExpr, Object object) {
        if ((callExpr.funExpr != null) || (!compiler.Compiler.devMode()))
            callExpr.funExpr.accept(this, object);
        if ((callExpr.argExprs != null) || (!compiler.Compiler.devMode()))
            callExpr.argExprs.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.CastExpr castExpr, Object object) {
        if ((castExpr.type != null) || (!compiler.Compiler.devMode()))
            castExpr.type.accept(this, object);
        if ((castExpr.expr != null) || (!compiler.Compiler.devMode()))
            castExpr.expr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.CompExpr compExpr, Object object) {
        if ((compExpr.recExpr != null) || (!compiler.Compiler.devMode()))
            compExpr.recExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.NameExpr nameExpr, Object object) {
        return null;
    }

    @Override
    public Object visit(AST.PfxExpr pfxExpr, Object object) {
        if ((pfxExpr.subExpr != null) || (!compiler.Compiler.devMode()))
            pfxExpr.subExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.SfxExpr sfxExpr, Object object) {
        if ((sfxExpr.subExpr != null) || (!compiler.Compiler.devMode()))
            sfxExpr.subExpr.accept(this, object);
        return null;
    }

    @Override
    public Object visit(AST.SizeExpr sizeExpr, Object object) {
        if ((sizeExpr.type != null) || (!compiler.Compiler.devMode()))
            sizeExpr.type.accept(this, object);
        return null;
    }
}
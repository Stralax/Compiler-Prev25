package compiler;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.*;

import compiler.common.report.*;
import compiler.phase.lexan.*;
import compiler.phase.synan.*;
import compiler.phase.abstr.*;
import compiler.phase.seman.*;
import compiler.phase.memory.*;
import compiler.phase.imcgen.*;
import compiler.phase.imclin.*;
import compiler.phase.asmgen.*;
import compiler.phase.livean.*;
import compiler.phase.regall.*;
import compiler.phase.compiler_phase.*;

// make OPTIONS=--target-phase=abstr fibo


/**
 * The Prev25 compiler.
 * 
 * @author bostjan.slivnik@fri.uni-lj.si
 */
public class Compiler {

	/** (Unused but included to keep javadoc happy.) */
	private Compiler() {
		throw new Report.InternalError();
	}

	/** Names of command line options. */
	private static final HashSet<String> cmdLineOptNames = new HashSet<String>(Arrays.asList("--src-file-name",
			"--dst-file-name", "--target-phase", "--logged-phase", "--xml", "--xsl", "--dev-mode", "--num-regs"));

	/** Values of command line options indexed by their command line option name. */
	private static final HashMap<String, String> cmdLineOptValues = new HashMap<String, String>();

	/** All valid phases name of the compiler. */
	private static final Vector<String> phaseNames = new Vector<String>(
			Arrays.asList("none", "all", "lexan", "synan", "abstr", "seman", "memory", "imcgen", "imclin", "asmgen", "livean", "regall", "compiler"));

	/**
	 * Returns the value of a command line option.
	 *
	 * @param cmdLineOptName Command line option name.
	 * @return Command line option value.
	 */
	public static final String cmdLineOptValue(final String cmdLineOptName) {
		return cmdLineOptValues.get(cmdLineOptName);
	}

	/** Specifies whether the compiler is run in the development mode. */
	private static boolean devMode = false;

	/**
	 * Returns information on whether the compiler is run in the development mode.
	 * 
	 * @return {@code true} if the compiler is run in the development mode,
	 *         {@code false} otherwise.
	 */
	public static final boolean devMode() {
		return devMode;
	}

	/**
	 * The compiler's main driver running all phases one after another.
	 * 
	 * @param opts Command line arguments (see {@link compiler}).
	 */
	public static void main(final String[] opts) {
		try {
			Report.info("This is Prev25 compiler:");
			int numRegister = 15;
			// Scan the command line.
			for (int optc = 0; optc < opts.length; optc++) {
				if (opts[optc].startsWith("--")) {
					// Command line option.
					final String cmdLineOptName = opts[optc].replaceFirst("=.*", "");
					final String cmdLineOptValue = opts[optc].replaceFirst("^[^=]*=", "");
					if (!cmdLineOptNames.contains(cmdLineOptName)) {
						Report.warning("Unknown command line option '" + cmdLineOptName + "'.");
						continue;
					}
					if (cmdLineOptValues.get(cmdLineOptName) == null) {
						// Not yet successfully specified command line option.

						// Check the value of the command line option.
						if (cmdLineOptName.equals("--target-phase") && (!phaseNames.contains(cmdLineOptValue))) {
							Report.warning("Illegal phase specification in '" + opts[optc] + "' ignored.");
							continue;
						}
						if (cmdLineOptName.equals("--logged-phase") && (!phaseNames.contains(cmdLineOptValue))) {
							Report.warning("Illegal phase specification in '" + opts[optc] + "' ignored.");
							continue;
						}
						if (cmdLineOptName.equals("--dev-mode") && (!cmdLineOptValue.matches("on|off"))) {
							Report.warning("Illegal value in '" + opts[optc] + "' ignored.");
							continue;
						}

						cmdLineOptValues.put(cmdLineOptName, cmdLineOptValue);
					} else {
						// Repeated specification of a command line option.
						Report.warning("Command line option '" + opts[optc] + "' ignored.");
						continue;
					}
				} else {
					// Source file name.
					if (cmdLineOptValues.get("--src-file-name") == null) {
						cmdLineOptValues.put("--src-file-name", opts[optc]);
					} else {
						Report.warning("Source file '" + opts[optc] + "' ignored.");
						continue;
					}
				}
			}
			// Check the command line option values.
			if (cmdLineOptValues.get("--src-file-name") == null) {
				try {
					// Source file has not been specified, so consider using the last modified
					// prev25 file in the working directory.
					final String currWorkDir = new File(".").getCanonicalPath();
					FileTime latestTime = FileTime.fromMillis(0);
					Path latestPath = null;
					for (final Path path : java.nio.file.Files.walk(Paths.get(currWorkDir))
							.filter(path -> path.toString().endsWith(".prev25")).toArray(Path[]::new)) {
						final FileTime time = Files.getLastModifiedTime(path);
						if (time.compareTo(latestTime) > 0) {
							latestTime = time;
							latestPath = path;
						}
					}
					if (latestPath != null) {
						cmdLineOptValues.put("--src-file-name", latestPath.toString());
						Report.warning("Source file not specified, using '" + latestPath.toString() + "'.");
					}
				} catch (final IOException __) {
					throw new Report.Error("Source file not specified.");
				}

				if (cmdLineOptValues.get("--src-file-name") == null) {
					throw new Report.Error("Source file not specified.");
				}
			}
			if (cmdLineOptValues.get("--dst-file-name") == null) {
				cmdLineOptValues.put("--dst-file-name",
						// TODO: Insert the appropriate file suffix.
						cmdLineOptValues.get("--src-file-name").replaceFirst("\\.[^./]*$", ".TODO"));
			}
			if (cmdLineOptValues.get("--target-phase") == null)
				cmdLineOptValues.put("--target-phase", "all");
			if (cmdLineOptValues.get("--logged-phase") == null)
				cmdLineOptValues.put("--logged-phase", "none");
			devMode = ("on".equals(cmdLineOptValues.get("--dev-mode")));
			
			if (cmdLineOptValues.get("--num-regs") != null){
				try{
					numRegister = Integer.parseInt(cmdLineOptValues.get("--num-regs"));
				}
				catch (NumberFormatException e) {
					throw new Report.Error("Error: --num-regs requires an integer");
				}
			}
			// Carry out the compilation phase by phase.
			while (true) {

				if (cmdLineOptValues.get("--target-phase").equals("none"))
					break;

				// Lexical analysis.
				if (cmdLineOptValues.get("--target-phase").equals("lexan")) {
					try (final LexAn lexan = new LexAn()) {
						while (lexan.lexer.nextToken().getType() != LexAn.LocLogToken.EOF) {
						}
					}
					break;
				}
				

				// Syntax analysis.
				try (LexAn lexan = new LexAn(); SynAn synan = new SynAn(lexan)) {
					SynAn.tree = synan.parser.source();
					synan.log(SynAn.tree);
				}
				if (cmdLineOptValues.get("--target-phase").equals("synan"))
					break;

				// Abstract syntax.
				try (Abstr abstr = new Abstr()) {
					Abstr.tree = (AST.Nodes<AST.FullDefn>) SynAn.tree.ast;
					SynAn.tree = null;
					Abstr.Logger logger = new Abstr.Logger(abstr.logger);
					Abstr.tree.accept(logger, "Nodes<Defn>");
				}
				if (cmdLineOptValues.get("--target-phase").equals("abstr"))
					break;

				// Semantic analysis.
				try (SemAn seman = new SemAn()) {
					Abstr.tree.accept(new NameResolver(), null);
					Abstr.tree.accept(new TypeResolver(), null);
					// Abstr.tree.accept(new TypeChecker(), null);
					Abstr.Logger logger = new Abstr.Logger(seman.logger);
					logger.addSubvisitor(new SemAn.Logger(seman.logger));
					Abstr.tree.accept(logger, "Nodes<Defn>");
				}
				if (cmdLineOptValues.get("--target-phase").equals("seman"))
					break;

				//Memory.
				try (Memory memory = new Memory()) {
					Abstr.tree.accept(new MemEvaluator(), null);
					Abstr.Logger logger = new Abstr.Logger(memory.logger);
					logger.addSubvisitor(new SemAn.Logger(memory.logger));
					logger.addSubvisitor(new Memory.Logger(memory.logger));
					Abstr.tree.accept(logger, "Nodes<Defn>");
				}
				if (cmdLineOptValues.get("--target-phase").equals("memory"))
					break;

				// Intermediate code generation.
				try (ImcGen imcGen = new ImcGen()) {
					Abstr.tree.accept(new ImcGenerator(), null);
					Abstr.Logger logger = new Abstr.Logger(imcGen.logger);
					logger.addSubvisitor(new SemAn.Logger(imcGen.logger));
					logger.addSubvisitor(new Memory.Logger(imcGen.logger));
					logger.addSubvisitor(new ImcGen.Logger(imcGen.logger));
					Abstr.tree.accept(logger, "AstDefn");
				}
				if (cmdLineOptValues.get("--target-phase").equals("imcgen"))
					break;

				// Linearization of intermediate code.
				try (ImcLin imclin = new ImcLin()) {
					Abstr.tree.accept(new ChunkGenerator(), null);
					imclin.log();

					// if (true) {
					// 	Interpreter interpreter = new Interpreter(ImcLin.dataChunks(), ImcLin.codeChunks());
					// 	System.out.println("EXIT CODE: " + interpreter.run("_main"));
					// }
				}
				if (cmdLineOptValues.get("--target-phase").equals("imclin"))
					break;

				// AsmGen 
				try (AsmGen asmgen = new AsmGen()) {
					// // Abstr.tree.accept(new ChunkGenerator(), null); // Ako se odlucis za visitora
					// imclin.log();
					asmgen.makeAsmCommand();
					//System.out.println("-------------------------------------------------------------");
					// for(var ukaz : asmgen.ukazi()){
					// 	CommandType.Useable useable = AsmGen.defUseVariable.get(ukaz);
					// 	String init = ukaz.toString();
					// 	if (init.contains("\n")) {
					// 	   init = init.replaceAll("\n", "");
					// 	}
					// 	if(ukaz instanceof CommandType.Move){
					// 		if(useable != null){
					// 			System.out.println(String.format("%-30s# (MOVE)%5s%s", init, "", useable.toString()));
					// 		}
					// 		else{
					// 			System.out.println(String.format("%-30s# (MOVE)%5s%s", init));
					// 		}
					// 	}
					// 	else{
					// 		String condition = (AsmGen.conditions.get(ukaz) != null) ? AsmGen.conditions.get(ukaz) : "";
					// 		if(useable != null){
					// 			//System.out.println(String.format("%-25s        %5s%s", init, "", useable.toString()));
					// 			if(!condition.equals("")){
					// 				System.out.println(String.format("%-30s%5s%s", init, condition, useable.toString()));
					// 			}
					// 			else{
					// 				System.out.println(String.format("%-30s#            %s", init, useable.toString()));	
					// 			}
					// 		}
					// 		else{
					// 			System.out.println(String.format("%-30s%5s", init, condition));
					// 		}
					// 	}
					// }

					
				}
				if (cmdLineOptValues.get("--target-phase").equals("asmgen"))
					break;

				ArrayList<CommandType.Command>  trenutniUkazi;

				// livEan 
				try (Livean livean = new Livean()) {
					
					AsmGen asmgen = new AsmGen();
					asmgen.makeAsmCommand();
					//livean.getTableInOut(asmgen.ukazi());
					trenutniUkazi = asmgen.ukazi();
					HashMap<CommandType.Command, CommandType.LiveanType> liveAnalysis = livean.getTableInOut(trenutniUkazi);
					//System.out.println("-------------------------------------------------------------");
					// for (var ukaz : asmgen.ukazi()) {
					// 	CommandType.LiveanType liveness = Livean.inOutVariable.get(ukaz);
					// 	String useable = (AsmGen.defUseVariable.get(ukaz) != null) ? AsmGen.defUseVariable.get(ukaz).toString() : "";
					// 	String init = ukaz.toString().replaceAll("\n", "");
					// 	String condition = (AsmGen.conditions.get(ukaz) != null) ? AsmGen.conditions.get(ukaz) : "";
						
					// 	// Only show liveness info if it exists and has content
					// 	boolean showLiveness = liveness != null && 
					// 						(!liveness.in.isEmpty() || !liveness.out.isEmpty());
						
					// 	if (ukaz instanceof CommandType.Move) {
					// 		if (showLiveness) {
					// 			System.out.println(" *  " + liveness.toString());
					// 		}
					// 		System.out.println(String.format("%-60s# (MOVE) %s", init, useable));
					// 	} else {
					// 		if (showLiveness) {
					// 			System.out.println(" *  " + liveness.toString());
					// 		}
					// 		System.out.println(String.format("%-60s%s%s", 
					// 			init, 
					// 			condition,
					// 			useable.isEmpty() ? "" : " " + useable));
					// 	}
					// }

					// System.out.println("---------------------------------------------------------");
					// // 3. Build interference graph
					// InterferenceGraph interferenceGraph = InterferenceGraph.buildFromLiveAnalysis(
					// 	asmgen.ukazi(),       // List of assembly commands
					// 	liveAnalysis,         // Live variable analysis results
					// 	AsmGen.defUseVariable // DEF/USE information from AsmGen
					// );

					// // 4. Now you can use the interference graph for register allocation
					// System.out.println(interferenceGraph.toString());
					// System.out.println(interferenceGraph.getMoveConnections());
					
				}
				if (cmdLineOptValues.get("--target-phase").equals("livean"))
					break;


				// Dodeljivanje registrov.
				try (Regall regall = new Regall()) {
					System.out.println("Register number: " + numRegister);
					AsmGen asmgen = new AsmGen();
					Livean livean = new Livean();
					regall.numRegister = numRegister;
					//HashMap<CommandType.Command, CommandType.Useable> defUse = AsmGen.defUseVariable;
					ArrayList<CommandType.Command> registarskiUkazi = new ArrayList<>();
					while (regall.result == false){

						// for(CommandType.Command cmd : trenutniUkazi){
						// 	String useable = (AsmGen.defUseVariable.get(cmd) != null) ? AsmGen.defUseVariable.get(cmd).toString() : "";
						// 	System.out.println(cmd + "         # "+ useable);
						// }

						HashMap<CommandType.Command, CommandType.LiveanType> liveAnalysis = livean.getTableInOut(trenutniUkazi);
						
						InterferenceGraph interferenceGraph = InterferenceGraph.buildFromLiveAnalysis(
							trenutniUkazi,       // List of assembly commands
							liveAnalysis,         // Live variable analysis results
							AsmGen.defUseVariable // DEF/USE information from AsmGen
						);
						
						registarskiUkazi = regall.dodeliRegistre(interferenceGraph);
						// FALI PONOVNO RACUNANJE USE, DEF, ODNOSNO DA SE PROSLI ZAPIS PRILAGODI SA NOVIM UKAZIMA verovatno samo dodavanje DEF, USE
						// DODAJ UKAZE U trenutniUkazi;
						
						//System.out.println(interferenceGraph.toString());

						if(regall.result){
							break;
						}

						//trenutniUkazi = regall.popraviUkaze(trenutniUkazi, regall.coloring);
						trenutniUkazi = regall.splitAndReallocate(trenutniUkazi, regall.coloring, numRegister);
						//System.out.println(interferenceGraph.getMoveConnections());
						// break;
					}

					// for(CommandType.Command cmd : registarskiUkazi){
					// 	System.out.println(cmd);
					// }

					// ZAVRSENA FAZA
					System.out.println("---------------------------------------------------------");
					CompilerPhase comp = new CompilerPhase();
					registarskiUkazi = comp.preurediKodo(registarskiUkazi);
					registarskiUkazi = comp.dodajPrologEpilog(registarskiUkazi);
					for(CommandType.Command cmd : registarskiUkazi){
						System.out.println(cmd);
						if(cmd instanceof CommandType.Decorator){
							CommandType.Decorator dec = (CommandType.Decorator) cmd; 
							if(dec.name.equals(".text")){
								System.out.println(
									"""
									_start: # real entrypoint of asm prg
									# set some regs
									li gp, 0 # should be data
									li tp, 0x0000000100000000 # heap
									li sp, 0x00000000FFFFFFF0 # stack
									mv s0, sp # fp = s0
									call _main  # jump to target and save position to ra
									ld a0, 0(sp)
									li a7, 93
									ecall

									""");
							}
						}
					}

					Library lib = new Library();
					lib.dopolniInIzpisiDodatek(registarskiUkazi);

				}
				if (cmdLineOptValues.get("--target-phase").equals("regall"))
					break;

				// Do not loop... ever.
				break;
			}

			// Let's hope we ever come this far.
			// But beware:
			// 1. The generated translation of the source file might be erroneous :-o
			// 2. The source file might not be what the programmer intended it to be ;-)
			Report.info("Done.");
		} catch (final Report.Error error) {
			System.err.println(error.getMessage());
			System.exit(1);
		}
	}

}

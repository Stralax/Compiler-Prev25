package compiler.phase.seman;

import java.util.*;


/**
 * 
 * Za kreiranje novih tipov strukture in uniona
 * */ 
public class NewDefTypes {

	/**
	 * new constructor
	 */
    NewDefTypes(){

    }

    /**
	 * Strukture
	 */
	public List<Struct> structures = new ArrayList<>();

	/**
	 * Unije
	 */
	public List<Union> unions = new ArrayList<>();

	/**
	 * Predstavitev Strukture
	 */
	public static class Struct {
		/**
		 * name
		 */
		public String name; 
		
		/**
		 * types
		 */
		public List<TYP.Type> types;
		
		/**
		 * names
		 */
		public List<String> names;

		/**
		 * Konstruktor
		 * @param name name
		 * @param names names
		 * @param types types
		 */
		public Struct(String name, List<String>  names, List<TYP.Type>  types){
			this.name = name;
			this.types = types;
			this.names = names;
		}
	}

    /**
	 * searchStructureName
	 * @param value value
	 * @return {@code true} int
	 */
	public int searchStructureName(String value){
		int i = 0;
		for(Struct s : structures){
			if(s.name.equals(value)){
				return i;
			}
			i++;
		}
		return -1;
	}

    /**
	 * searchStructureType
	 * @param position position
	 * @param value value
	 * @return {@code true} int
	 */
	public int searchStructureType(int position, String value){
		int i = 0;
	
		for(String ime : structures.get(position).names){
			if(ime.equals(value)){
				return i;
			}
			i++;
		}
		return -1;
	}

	/**
	 * Predstavitev Strukture
	 */
	public static class Union {
		/**
		 * name
		 */
		public String name; 
		
		/**
		 * types
		 */
		public List<TYP.Type> types;
		
		/**
		 * names
		 */
		public List<String> names;

		/**
		 * Konstruktor
		 * @param name name
		 * @param names names
		 * @param types types
		 */
		public Union(String name, List<String>  names, List<TYP.Type>  types){
			this.name = name;
			this.types = types;
			this.names = names;
		}
	}

    /**
	 * searchUnionName
	 * @param value value
	 * @return {@code true} int
	 */
	public int searchUnionName(String value){
		int i = 0;
		for(Union s : unions){
			if(s.name.equals(value)){
				return i;
			}
			i++;
		}
		return -1;
	}

    /**
	 * searchUnionType
	 * @param position position
	 * @param value value
	 * @return {@code true} int
	 */
	public int searchUnionType(int position, String value){
		int i = 0;
	
		for(String ime : unions.get(position).names){
			if(ime.equals(value)){
				return i;
			}
			i++;
		}
		return -1;
	}

}

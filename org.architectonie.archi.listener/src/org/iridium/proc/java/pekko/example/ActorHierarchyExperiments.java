package org.iridium.proc.java.pekko.example;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.ActorSystem;

public class ActorHierarchyExperiments {
	  public static void main(String[] args) {
	    extracted();
	  }

	  /**
 	  * 
 	  */
	  public static void extracted() {
		ActorRef<String> testSystem = ActorSystem.create(Main.create(), "iridiumSystem");
	    testSystem.tell("start");
	  }
}
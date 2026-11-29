

## installation

### Dans pom.xml

        <!-- Dépôt Maven Central (layout par défaut) -->
        <repository>
            <id>central</id>
            <url>https://repo.maven.apache.org/maven2</url>
            <releases><enabled>true</enabled></releases>
            <snapshots><enabled>false</enabled></snapshots>
        </repository>


        <repository>
            <id>mvnrepository</id>
            <url>https://mvnrepository.com/maven2</url>
            <releases><enabled>true</enabled></releases>
            <snapshots><enabled>false</enabled></snapshots>
        </repository>

## Par commande

mvn install -Dmaven.repo.url=https://repo1.maven.org/maven2/

mvn dependency:get -Dartifact=io.libp2p:jvm-libp2p:1.2.2-RELEASE -U


<!-- Source: https://mvnrepository.com/artifact/io.libp2p/jvm-libp2p -->
<dependency>
    <groupId>io.libp2p</groupId>
    <artifactId>jvm-libp2p</artifactId>
    <version>1.2.2-RELEASE</version>
    <scope>runtime</scope>
</dependency>


    <!-- LibP2P Core (contient la classe LibP2p) -->
    <dependency>
        <groupId>io.libp2p</groupId>
        <artifactId>jvm-libp2p-core</artifactId>
        <version>1.2.2-RELEASE</version>
    </dependency>

    <!-- Autres dépendances requises par LibP2P -->
    <dependency>
        <groupId>io.libp2p</groupId>
        <artifactId>jvm-libp2p-tcp</artifactId>
        <version>1.2.2-RELEASE</version>
    </dependency>
    <dependency>
        <groupId>io.libp2p</groupId>
        <artifactId>jvm-libp2p-yamux</artifactId>
        <version>1.2.2-RELEASE</version>
    </dependency>
    <dependency>
        <groupId>io.libp2p</groupId>
        <artifactId>jvm-libp2p-noise</artifactId>
        <version>1.2.2-RELEASE</version>
    </dependency>




### Pb de desalignement Typco et mon Plugin :
###
Solution 1 : Aligner la version OSGi sur la version Maven (recommandé)
1. Modifie le MANIFEST.MF
Ouvre le fichier META-INF/MANIFEST.MF de ton plugin org.architectonie.archi.listener et remplace :
text
Copier

Bundle-Version: 1.0.0.qualifier



par :
text
Copier

Bundle-Version: 5.7.0.SNAPSHOT





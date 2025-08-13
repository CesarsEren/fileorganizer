crear el jar con 

mvn clean package

usamos el : target/fileorganizer-1.0.0-jar-with-dependencies.jar

creamos el .bat

@echo off
java -jar "C:\Program Files\fileorganizer\fileorganizer.jar" %*

no olvides la carpeta fileorganizer en program files

================================================================================================
Añadir al PATH:

Botón derecho en Este PC → Propiedades → Configuración avanzada del sistema → Variables de entorno.

En PATH, añadir:


C:\Program Files\fileorganizer


y luego, en cualquier terminar usamos 

fileorganizer --path "C:\Users\Cesars\Downloads" --mode extensión

fileorganizer --path "C:\Users\Cesars\Downloads" --mode date

Hasta la versión V.1.0.0

Solo tenemos agrupación por FECHA YYYY-MM
y por extensión , o sea por .jpg .pdf .docx , etc.
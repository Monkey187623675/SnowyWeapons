#!/bin/sh
# Builds target/SnowyWeapons.jar (needs Java 21 + Maven installed)
mvn -q clean package && echo "Done -> target/SnowyWeapons.jar"

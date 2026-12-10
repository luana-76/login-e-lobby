# Executa como o jogador que morreu, no local da morte.
summon minecraft:zombie ~ ~ ~ {Tags:["zs_corpo_novo"],PersistenceRequired:1b,CustomName:'{"text":"Infectado","color":"dark_green"}',ArmorDropChances:[1.0f,1.0f,1.0f,1.0f],HandDropChances:[1.0f,0.0f]}
function zs:zumbi/morto/equipar
tag @e[type=minecraft:zombie,tag=zs_corpo_novo] remove zs_corpo_novo

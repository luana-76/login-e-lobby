# Chamada quando um zumbi acerta o jogador. 25% de chance de infectar.
advancement revoke @s only zs:infectar
function zs:util/aleatorio
scoreboard players operation #r zs_tmp %= #100 zs_tmp
execute if score #r zs_tmp matches ..24 unless score @s zs_infec matches 1.. run function zs:infeccao/infectar

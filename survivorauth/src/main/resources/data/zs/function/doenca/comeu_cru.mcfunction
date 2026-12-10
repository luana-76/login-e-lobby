# Comeu comida crua ou estragada: 60% de chance de intoxicação.
advancement revoke @s only zs:comer_cru
function zs:util/aleatorio
scoreboard players operation #r zs_tmp %= #100 zs_tmp
execute if score #r zs_tmp matches ..59 unless score @s zs_doenca matches 1.. run function zs:doenca/adoecer

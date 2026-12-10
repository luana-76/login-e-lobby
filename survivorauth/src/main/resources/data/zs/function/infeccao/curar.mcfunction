# Chamada quando o jogador come maçã dourada (comum ou encantada).
advancement revoke @s only zs:curar_infeccao
execute if score @s zs_infec matches 1.. run function zs:infeccao/curou

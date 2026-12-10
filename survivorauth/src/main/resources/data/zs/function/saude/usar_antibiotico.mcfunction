# Antibiótico: cura a infecção e a intoxicação.
advancement revoke @s only zs:usar_antibiotico
execute if score @s zs_infec matches 1.. run function zs:infeccao/curou
function zs:doenca/curar
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"O antibiótico fez efeito.","color":"gray"}]

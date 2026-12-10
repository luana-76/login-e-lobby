# Chamada por zs_tala (clicou com a tala). Imobiliza a perna ferida e consome uma tala.
scoreboard players set @s zs_tala 0
execute unless data entity @s SelectedItem.components."minecraft:custom_data"{zs_item:"tala"} run return 0
execute unless score @s zs_perna matches 1.. run tellraw @s [{"text":"\uE008","font":"zs:icones","color":"gray"},{"text":" "},{"text":"Sua perna não está machucada.","color":"gray"}]
execute if score @s zs_perna matches 1.. run function zs:saude/tala_ok

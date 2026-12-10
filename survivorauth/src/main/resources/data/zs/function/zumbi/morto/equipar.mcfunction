# Executa como o jogador morto. Pega os itens dropados perto e coloca no zumbi (melhor arma e melhor peça de cada slot).
scoreboard players set #arma zs_tmp 0
scoreboard players set #cab zs_tmp 0
scoreboard players set #pei zs_tmp 0
scoreboard players set #per zs_tmp 0
scoreboard players set #bot zs_tmp 0
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:stone_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:stone_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:wooden_sword"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:wooden_axe"}}] run function zs:zumbi/morto/dar_arma
execute if score #arma zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:trident"}}] run function zs:zumbi/morto/dar_arma
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:chainmail_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #cab zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:leather_helmet"}}] run function zs:zumbi/morto/dar_cabeca
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:chainmail_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #pei zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:leather_chestplate"}}] run function zs:zumbi/morto/dar_peito
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:chainmail_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #per zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:leather_leggings"}}] run function zs:zumbi/morto/dar_pernas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:netherite_boots"}}] run function zs:zumbi/morto/dar_botas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:diamond_boots"}}] run function zs:zumbi/morto/dar_botas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:iron_boots"}}] run function zs:zumbi/morto/dar_botas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:chainmail_boots"}}] run function zs:zumbi/morto/dar_botas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:golden_boots"}}] run function zs:zumbi/morto/dar_botas
execute if score #bot zs_tmp matches 0 as @e[type=item,distance=..6,limit=1,sort=nearest,nbt={Item:{id:"minecraft:leather_boots"}}] run function zs:zumbi/morto/dar_botas
